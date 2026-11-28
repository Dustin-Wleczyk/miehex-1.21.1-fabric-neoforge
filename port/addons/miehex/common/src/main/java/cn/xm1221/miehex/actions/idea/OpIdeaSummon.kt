package cn.xm1221.miehex.actions.idea

import at.petrak.hexcasting.api.casting.ParticleSpray
import at.petrak.hexcasting.api.casting.RenderedSpell
import at.petrak.hexcasting.api.casting.castables.SpellAction
import at.petrak.hexcasting.api.casting.eval.CastingEnvironment
import at.petrak.hexcasting.api.casting.getBlockPos
import at.petrak.hexcasting.api.casting.iota.Iota
import at.petrak.hexcasting.api.casting.mishaps.MishapInvalidIota
import at.petrak.hexcasting.api.misc.MediaConstants
import cn.xm1221.miehex.MieHexMod
import cn.xm1221.miehex.iota.IdeaIota
import net.minecraft.core.registries.BuiltInRegistries
import net.minecraft.core.registries.Registries
import net.minecraft.resources.Identifier
import net.minecraft.tags.TagKey
import net.minecraft.world.entity.EntitySpawnReason
import net.minecraft.world.entity.LivingEntity
import net.minecraft.world.entity.ai.attributes.Attributes
import net.minecraft.world.phys.Vec3

class OpIdeaSummon : SpellAction {
    override val argc: Int
        get() = 2

    override fun execute(args: List<Iota>, env: CastingEnvironment): SpellAction.Result {
        val pos = args.getBlockPos(0, argc)
        val idea = args[1] as? IdeaIota ?: throw MishapInvalidIota.of(args[1], 1, "class.idea")
        val id = Identifier.tryParse(idea.entityTypeId)
            ?: throw MishapInvalidIota.of(idea, 1, "class.bad_idea")
        val type = BuiltInRegistries.ENTITY_TYPE.get(id).orElseThrow {
            MishapInvalidIota.of(idea, 1, "class.bad_idea")
        }
        if (!type.value().canSummon() || type.`is`(CANNOT_SUMMON)) {
            throw MishapInvalidIota.of(idea, 1, "class.bad_idea")
        }
        env.assertPosInRangeForEditing(pos)
        if (type.value().create(env.world, EntitySpawnReason.NATURAL) !is LivingEntity) {
            throw MishapInvalidIota.of(idea, 1, "class.idea")
        }
        val cost = MediaConstants.CRYSTAL_UNIT + MediaConstants.DUST_UNIT * (
            idea.maxHealth * 10 + idea.movementSpeed * 1000 + idea.attackDamage * 100 + idea.armor * 50
        )
        if (!cost.isFinite() || cost < MediaConstants.CRYSTAL_UNIT ||
            listOf(idea.maxHealth, idea.movementSpeed, idea.attackDamage, idea.armor).any { !it.isFinite() || it < 0 }
        ) {
            throw MishapInvalidIota.of(idea, 1, "class.bad_idea")
        }
        val target = Vec3(pos.x.toDouble(), pos.y.toDouble(), pos.z.toDouble())
        return SpellAction.Result(
            object : RenderedSpell {
                override fun cast(env: CastingEnvironment) {
                    val entity = type.value().spawn(env.world, pos, EntitySpawnReason.NATURAL) as? LivingEntity
                        ?: return
                    entity.getAttribute(Attributes.MAX_HEALTH)?.baseValue = idea.maxHealth
                    entity.getAttribute(Attributes.MOVEMENT_SPEED)?.baseValue = idea.movementSpeed
                    entity.getAttribute(Attributes.ATTACK_DAMAGE)?.baseValue = idea.attackDamage
                    entity.getAttribute(Attributes.ARMOR)?.baseValue = idea.armor
                    entity.setPos(target.x, target.y, target.z)
                }
            },
            cost.toLong(),
            listOf(ParticleSpray.burst(target, 2.0, 5)),
            1,
        )
    }

    companion object {
        private val CANNOT_SUMMON = TagKey.create(Registries.ENTITY_TYPE, MieHexMod.id("can_not_summon"))
    }
}
