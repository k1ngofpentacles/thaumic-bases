package dev.movingcastle.thaumicbases.registry;

import com.mojang.serialization.Codec;
import dev.movingcastle.thaumicbases.ThaumicBases;
import dev.movingcastle.thaumicbases.ukulele.HealthPin;
import java.util.function.Supplier;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

/** Player data attachments (B12b). */
public final class TBAttachments {
    public static final DeferredRegister<AttachmentType<?>> ATTACHMENTS = DeferredRegister.create(NeoForgeRegistries.Keys.ATTACHMENT_TYPES, ThaumicBases.MODID);

    /**
     * The original's {@code TB.TaintProgress} marker (ItemConcentratedTaint.java:146-147): set once when Concentrated Taint is drunk at full health in the
     * Nether, at or below the depth line. <b>Nothing reads it</b>, as in the original (which registers no research of that name either).
     */
    public static final Supplier<AttachmentType<Boolean>> TAINT_PROGRESS = ATTACHMENTS.register("taint_progress",
            () -> AttachmentType.builder(() -> Boolean.FALSE).serialize(Codec.BOOL).copyOnDeath().build());

    /** The resistance song's pin on a living entity: not saved (a pin lasts at most seconds), enforced by {@code HealthPinEvents}. */
    public static final Supplier<AttachmentType<HealthPin>> HEALTH_PIN = ATTACHMENTS.register("health_pin",
            () -> AttachmentType.<HealthPin>builder(() -> null).build());

    /**
     * The bracelet cast key's own cooldown (U-3: each hand its own cooldown): the game time it ends, 0 when ready. Not saved, as the host's
     * {@code CASTER_COOLDOWN}; the owner's client is told by {@code BraceletCooldownPayload}. Read it through {@code BraceletApi.cooldown}.
     */
    public static final Supplier<AttachmentType<Long>> BRACELET_COOLDOWN = ATTACHMENTS.register("bracelet_cooldown",
            () -> AttachmentType.builder(() -> 0L).build());

    private TBAttachments() {
    }
}
