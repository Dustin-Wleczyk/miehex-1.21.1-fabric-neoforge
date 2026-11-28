package cn.xm1221.miehex.iota;

import at.petrak.hexcasting.api.casting.eval.CastingEnvironment;
import org.jetbrains.annotations.Nullable;

import at.petrak.hexcasting.api.casting.eval.CastResult;
import at.petrak.hexcasting.api.casting.eval.ResolvedPatternType;
import at.petrak.hexcasting.api.casting.eval.sideeffects.OperatorSideEffect;
import at.petrak.hexcasting.api.casting.eval.vm.CastingVM;
import at.petrak.hexcasting.api.casting.eval.vm.SpellContinuation;
import at.petrak.hexcasting.api.casting.iota.Iota;
import at.petrak.hexcasting.api.casting.math.HexDir;
import at.petrak.hexcasting.api.casting.math.HexPattern;
import at.petrak.hexcasting.api.casting.mishaps.Mishap;
import at.petrak.hexcasting.common.lib.hex.HexEvalSounds;
import cn.xm1221.miehex.api.casting.mishap.MishapBrokenMishap;
import cn.xm1221.miehex.util.MapUtil;
import com.google.gson.JsonParseException;
import com.google.gson.JsonParser;
import com.mojang.serialization.Codec;
import com.mojang.serialization.JsonOps;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentSerialization;
import net.minecraft.network.chat.HoverEvent;
import net.minecraft.network.chat.Style;
import net.minecraft.server.level.ServerLevel;
import org.apache.commons.lang3.builder.HashCodeBuilder;
import org.jetbrains.annotations.NotNull;

import java.util.List;

public class MishapIota extends Iota {
    public final Mishap value;

    private final Component errormessage;
    private final int key;

    public static final Codec<MishapIota> CODEC = RecordCodecBuilder.create(instance ->
        instance.group(
                Codec.INT.fieldOf("key").forGetter(MishapIota::getKey),
                Codec.STRING.fieldOf("message").forGetter(MishapIota::getErrormessageCode)
        ).apply(instance,MishapIota::create)
    );


    public static MishapIota create(int key, String errormessagecode) {
        Component message;
        try {
            message = ComponentSerialization.CODEC.parse(JsonOps.INSTANCE, JsonParser.parseString(errormessagecode))
                    .result().orElse(Component.empty());
        } catch (JsonParseException malformed) {
            message = Component.empty();
        }
        Mishap stored = MapUtil.MISHAPS.get(key);
        return new MishapIota(stored == null ? new MishapBrokenMishap(message) : stored, message, key);
    }

    public MishapIota(Mishap mishap, Component errormessage) {
        this(mishap, errormessage, mishap.hashCode());
        MapUtil.MISHAPS.put(key, value);
    }

    private MishapIota(Mishap mishap, Component errormessage, int key) {
        super(() -> MishapIotaType.INSTANCE);
        this.value = mishap;
        this.errormessage = errormessage;
        this.key = key;
    }

    @Override
    public boolean isTruthy(@Nullable CastingEnvironment env) {
        return false;
    }

    @Override
    protected boolean toleratesOther(Iota iota) {
        if(iota instanceof MishapIota){
            if(this.getKey()==((MishapIota) iota).getKey()){
                return true;
            }
        }
        return false;
    }

    @Override
    public Component display() {

        if(this.value instanceof MishapBrokenMishap){
            return Component.literal("Mishap@Broken")
                    .withStyle(ChatFormatting.BOLD)
                    .withStyle(ChatFormatting.RED)
                    .withStyle(Style.EMPTY.withHoverEvent(new HoverEvent.ShowText(this.errormessage)));

        }
        return Component.literal("Mishap@").append(String.valueOf(this.value.hashCode()))
                .withStyle(ChatFormatting.BOLD)
                .withStyle(ChatFormatting.RED)
                .withStyle(Style.EMPTY.withHoverEvent(new HoverEvent.ShowText(this.errormessage)));
    }

    @Override
    public int hashCode() {
        return HashCodeBuilder.reflectionHashCode(this);
    }

    public Mishap getValue() {
        return value;
    }

    @Override
    public @NotNull CastResult execute(CastingVM vm, ServerLevel world, SpellContinuation continuation) {
        return new CastResult(
                this,
                continuation,
                null,  // Should never matter
                List.of(
                        new OperatorSideEffect.DoMishap(
                                this.getValue(),
                                new Mishap.Context(HexPattern.fromAngleString("", HexDir.WEST, false), null)
                        )
                ),
                ResolvedPatternType.ERRORED,
                HexEvalSounds.MISHAP.get());
    }

    @Override
    public boolean executable() {
        return true;
    }

    public int getKey(){
        return key;
    }

    public Component getErrormessage() {
        return errormessage;
    }

    public String getErrormessageCode() {
        return ComponentSerialization.CODEC.encodeStart(JsonOps.INSTANCE, errormessage).getOrThrow().toString();
    }


}
