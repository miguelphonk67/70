package com.hiddendoors;

import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.network.NetworkHooks;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.core.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.core.animation.AnimatableManager;
import software.bernie.geckolib.core.animation.AnimationController;
import software.bernie.geckolib.core.animation.AnimationState;
import software.bernie.geckolib.core.animation.RawAnimation;
import software.bernie.geckolib.core.object.PlayState;
import software.bernie.geckolib.util.GeckoLibUtil;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

public class HiddenDoorEntity extends Entity implements GeoEntity {
    private static final EntityDataAccessor<Boolean> UNLOCKED =
            SynchedEntityData.defineId(HiddenDoorEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Boolean> OPEN =
            SynchedEntityData.defineId(HiddenDoorEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Optional<UUID>> DEFENDER =
            SynchedEntityData.defineId(HiddenDoorEntity.class, EntityDataSerializers.OPTIONAL_UUID);
    private static final EntityDataAccessor<Optional<UUID>> ATTACKER =
            SynchedEntityData.defineId(HiddenDoorEntity.class, EntityDataSerializers.OPTIONAL_UUID);
    /** Parte de la barra que ocupa el azul (0..1). 0.5 = igualdad. */
    private static final EntityDataAccessor<Float> PROGRESS =
            SynchedEntityData.defineId(HiddenDoorEntity.class, EntityDataSerializers.FLOAT);

    private static final RawAnimation CLOSED = RawAnimation.begin().thenLoop("animation.hidden_door.closed");
    private static final RawAnimation OPENED = RawAnimation.begin().thenLoop("animation.hidden_door.opened");
    private static final RawAnimation OPEN_ANIM = RawAnimation.begin().thenPlayAndHold("animation.hidden_door.open");
    private static final RawAnimation CLOSE_ANIM = RawAnimation.begin().thenPlayAndHold("animation.hidden_door.close");

    private final DoorKind kind;
    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);

    // solo servidor
    private int resetEpoch = -1;
    private final Map<UUID, Long> cooldowns = new HashMap<>();
    private long lastDefenderPress = -1L;
    private long lastAttackerPress = -1L;

    public HiddenDoorEntity(EntityType<? extends HiddenDoorEntity> type, Level level, DoorKind kind) {
        super(type, level);
        this.kind = kind;
        this.noPhysics = true;
    }

    public DoorKind getKind() { return kind; }
    public boolean isUnlocked() { return this.entityData.get(UNLOCKED); }
    public boolean isOpen() { return this.entityData.get(OPEN); }
    public Optional<UUID> getDefender() { return this.entityData.get(DEFENDER); }
    public Optional<UUID> getAttacker() { return this.entityData.get(ATTACKER); }
    public boolean isDefended() { return getDefender().isPresent(); }
    public boolean isStruggling() { return getDefender().isPresent() && getAttacker().isPresent(); }
    public float getProgress() { return this.entityData.get(PROGRESS); }

    // ---------------------------------------------------------------- datos

    @Override
    protected void defineSynchedData() {
        this.entityData.define(UNLOCKED, false);
        this.entityData.define(OPEN, false);
        this.entityData.define(DEFENDER, Optional.empty());
        this.entityData.define(ATTACKER, Optional.empty());
        this.entityData.define(PROGRESS, 0.5F);
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        this.entityData.set(UNLOCKED, tag.getBoolean("Unlocked"));
        this.entityData.set(OPEN, tag.getBoolean("Open"));
        this.resetEpoch = tag.contains("ResetEpoch") ? tag.getInt("ResetEpoch") : -1;
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        tag.putBoolean("Unlocked", isUnlocked());
        tag.putBoolean("Open", isOpen());
        tag.putInt("ResetEpoch", resetEpoch);
    }

    @Override
    public Packet<ClientGamePacketListener> getAddEntityPacket() {
        return NetworkHooks.getEntitySpawningPacket(this);
    }

    // ------------------------------------------------- orientacion y hitbox

    /** La puerta solo puede mirar a 0, 90, 180 o 270 grados. */
    @Override
    public void setYRot(float yRot) {
        super.setYRot(Math.round(yRot / 90.0F) * 90.0F);
    }

    /** Hitbox de 2 de ancho x 3 de alto x 1 de profundidad, alineada con la orientacion. */
    @Override
    public void setPos(double x, double y, double z) {
        this.setPosRaw(x, y, z);
        boolean alongX = Math.abs(Mth.sin(this.getYRot() * Mth.DEG_TO_RAD)) < 0.5F;
        double hx = alongX ? 1.0D : 0.5D;
        double hz = alongX ? 0.5D : 1.0D;
        this.setBoundingBox(new AABB(x - hx, y, z - hz, x + hx, y + 3.0D, z + hz));
    }

    @Override
    public AABB getBoundingBoxForCulling() {
        return this.getBoundingBox().inflate(2.0D);
    }

    @Override public boolean isPickable() { return !this.isRemoved(); }
    @Override public boolean canBeCollidedWith() { return !isOpen(); }
    @Override public boolean isPushable() { return false; }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (!this.level().isClientSide && source.getEntity() instanceof Player p && p.getAbilities().instabuild) {
            this.discard();
            return true;
        }
        return false;
    }

    @Override
    public void remove(RemovalReason reason) {
        if (!this.level().isClientSide) releaseAll(0L);
        super.remove(reason);
    }

    // ----------------------------------------------------------- distancias

    public double horizontalDistanceTo(Player p) {
        AABB b = getBoundingBox();
        double dx = Math.max(Math.max(b.minX - p.getX(), 0.0D), p.getX() - b.maxX);
        double dz = Math.max(Math.max(b.minZ - p.getZ(), 0.0D), p.getZ() - b.maxZ);
        return Math.sqrt(dx * dx + dz * dz);
    }

    public boolean verticallyInRange(Player p) {
        return p.getY() >= getY() - 1.0D && p.getY() <= getY() + 2.5D;
    }

    // ---------------------------------------------------------- interaccion

    @Override
    public InteractionResult interact(Player player, InteractionHand hand) {
        if (hand != InteractionHand.MAIN_HAND) return InteractionResult.PASS;
        if (this.level().isClientSide) return InteractionResult.SUCCESS;

        // puerta defendida: nadie puede abrirla/cerrarla mientras tanto
        if (isDefended()) {
            UUID id = player.getUUID();
            if (!id.equals(getDefender().orElse(null)) && !id.equals(getAttacker().orElse(null))) {
                DoorActions.message(player, "message.hiddendoors.defended");
            }
            return InteractionResult.CONSUME;
        }

        // ya fue abierta alguna vez: cualquiera, de cualquier team, la abre y la cierra
        if (isUnlocked()) {
            setOpen(!isOpen());
            return InteractionResult.CONSUME;
        }

        ItemStack held = player.getItemInHand(hand);
        if (!held.is(kind.key)) {
            player.displayClientMessage(Component.translatable("message.hiddendoors.needs_key",
                    kind.key.getDescription()).withStyle(ChatFormatting.RED), true);
            return InteractionResult.CONSUME;
        }

        String requiredTeam = DoorConfig.REQUIRED_TEAM.get();
        if (!requiredTeam.isEmpty()) {
            if (!requiredTeam.equals(DoorActions.teamName(player))) {
                DoorActions.message(player, "message.hiddendoors.wrong_team", requiredTeam);
                return InteractionResult.CONSUME;
            }
        }

        if (DoorConfig.CONSUME_KEY.get() && !player.getAbilities().instabuild) {
            held.shrink(1);
        }
        this.entityData.set(UNLOCKED, true);
        setOpen(true);
        return InteractionResult.CONSUME;
    }

    private void setOpen(boolean opening) {
        this.entityData.set(OPEN, opening);
        SoundEvent sound = opening ? ModSounds.DOOR_OPEN.get() : ModSounds.DOOR_CLOSE.get();
        this.level().playSound(null, this.getX(), this.getY() + 1.5D, this.getZ(), sound, SoundSource.BLOCKS, 1.0F, 1.0F);
        this.triggerAnim("door", opening ? "open" : "close");
    }

    /** Vuelve la puerta a como estaba al principio: cerrada y sin abrir nunca. */
    public void resetState() {
        releaseAll(0L);
        cooldowns.clear();
        boolean wasOpen = isOpen();
        this.entityData.set(UNLOCKED, false);
        if (wasOpen) setOpen(false);
        if (this.level().getServer() != null) {
            this.resetEpoch = DoorResetData.get(this.level().getServer()).epoch();
        }
    }

    // ------------------------------------------------------------ forcejeo

    @Override
    public void tick() {
        super.tick();
        if (this.level().isClientSide) return;

        if (this.tickCount % 20 == 0 || this.resetEpoch < 0) syncResetEpoch();
        tickParticipants();
    }

    private void syncResetEpoch() {
        if (this.level().getServer() == null) return;
        int global = DoorResetData.get(this.level().getServer()).epoch();
        if (this.resetEpoch < 0) {
            this.resetEpoch = global;
        } else if (this.resetEpoch < global) {
            resetState();
        }
    }

    private void tickParticipants() {
        Optional<UUID> def = getDefender();
        Optional<UUID> att = getAttacker();
        if (def.isEmpty() && att.isEmpty()) return;

        if (isOpen() || def.isEmpty() || !participantValid(def.get(), DoorConfig.DEFENDER_TEAM.get())) {
            releaseAll(0L);
            return;
        }
        if (att.isPresent() && !participantValid(att.get(), DoorConfig.ATTACKER_TEAM.get())) {
            releasePlayer(att.get(), 0L);
            this.entityData.set(ATTACKER, Optional.empty());
            this.entityData.set(PROGRESS, 0.5F);
        }
    }

    private boolean participantValid(UUID id, String team) {
        Player p = this.level().getPlayerByUUID(id);
        if (!(p instanceof ServerPlayer sp) || !sp.isAlive() || sp.isSpectator()) return false;
        if (!team.equals(DoorActions.teamName(sp))) return false;
        return horizontalDistanceTo(sp) <= DoorConfig.DEFEND_MAX_DISTANCE.get() + 1.0D && verticallyInRange(sp);
    }

    private boolean onCooldown(ServerPlayer p) {
        Long until = cooldowns.get(p.getUUID());
        if (until == null) return false;
        if (this.level().getGameTime() >= until) {
            cooldowns.remove(p.getUUID());
            return false;
        }
        return true;
    }

    private void faceDoor(ServerPlayer p) {
        double dx = this.getX() - p.getX();
        double dz = this.getZ() - p.getZ();
        float yaw = (float) (Mth.atan2(dz, dx) * (180.0D / Math.PI)) - 90.0F;
        p.connection.teleport(p.getX(), p.getY(), p.getZ(), yaw, 0.0F);
    }

    public void tryDefend(ServerPlayer p) {
        if (isDefended()) {
            DoorActions.message(p, "message.hiddendoors.defended");
            return;
        }
        if (onCooldown(p)) {
            DoorActions.message(p, "message.hiddendoors.cooldown");
            return;
        }
        this.entityData.set(DEFENDER, Optional.of(p.getUUID()));
        this.entityData.set(ATTACKER, Optional.empty());
        this.entityData.set(PROGRESS, 0.5F);
        faceDoor(p);
        DoorActions.runCommand(DoorConfig.DEFENDER_EMOTE_COMMAND.get(), p);
        this.level().playSound(null, this.getX(), this.getY() + 1.5D, this.getZ(), SoundEvents.SHIELD_BLOCK, SoundSource.BLOCKS, 0.8F, 0.8F);
    }

    public void tryAttack(ServerPlayer p) {
        if (!isDefended()) {
            DoorActions.message(p, "message.hiddendoors.no_defender");
            return;
        }
        if (getAttacker().isPresent()) {
            DoorActions.message(p, "message.hiddendoors.struggle_busy");
            return;
        }
        if (onCooldown(p)) {
            DoorActions.message(p, "message.hiddendoors.cooldown");
            return;
        }
        this.entityData.set(ATTACKER, Optional.of(p.getUUID()));
        this.entityData.set(PROGRESS, 0.5F);
        this.lastDefenderPress = -1L;
        this.lastAttackerPress = -1L;
        faceDoor(p);
        DoorActions.runCommand(DoorConfig.ATTACKER_EMOTE_COMMAND.get(), p);

        Player defender = this.level().getPlayerByUUID(getDefender().get());
        Component msg = Component.translatable("message.hiddendoors.struggle_start").withStyle(ChatFormatting.YELLOW);
        p.displayClientMessage(msg, true);
        if (defender != null) defender.displayClientMessage(msg, true);
    }

    /** El jugador pulso G estando ya dentro de un forcejeo/defensa. Solo el defensor solitario puede soltar. */
    public void playerPressedG(ServerPlayer p) {
        if (isStruggling()) return;
        if (p.getUUID().equals(getDefender().orElse(null))) {
            releaseAll(0L);
        }
    }

    public void pressSpace(ServerPlayer p) {
        if (!isStruggling()) return;
        long now = this.level().getGameTime();
        float step = DoorConfig.PRESS_STEP.get().floatValue();
        float progress = getProgress();
        UUID id = p.getUUID();

        if (id.equals(getDefender().orElse(null))) {
            if (now == lastDefenderPress) return; // maximo 1 pulsacion por tick
            lastDefenderPress = now;
            progress += step;
        } else if (id.equals(getAttacker().orElse(null))) {
            if (now == lastAttackerPress) return;
            lastAttackerPress = now;
            progress -= step;
        } else {
            return;
        }

        progress = Mth.clamp(progress, 0.0F, 1.0F);
        this.entityData.set(PROGRESS, progress);
        if (progress >= 1.0F) defenderWins();
        else if (progress <= 0.0F) attackerWins();
    }

    private long cooldownTicks() {
        return DoorConfig.COOLDOWN_SECONDS.get() * 20L;
    }

    /** El azul llena la barra: el rojo es repelido y el azul sigue defendiendo. */
    private void defenderWins() {
        UUID att = getAttacker().orElse(null);
        Player defender = getDefender().map(id -> this.level().getPlayerByUUID(id)).orElse(null);
        Player attacker = att == null ? null : this.level().getPlayerByUUID(att);
        if (att != null) releasePlayer(att, cooldownTicks());
        this.entityData.set(ATTACKER, Optional.empty());
        this.entityData.set(PROGRESS, 0.5F);
        this.level().playSound(null, this.getX(), this.getY() + 1.5D, this.getZ(), SoundEvents.ANVIL_LAND, SoundSource.BLOCKS, 0.6F, 1.4F);
        if (defender != null) defender.displayClientMessage(Component.translatable("message.hiddendoors.defender_won").withStyle(ChatFormatting.GREEN), true);
        if (attacker != null) DoorActions.message(attacker, "message.hiddendoors.attacker_lost");
    }

    /** El rojo llena la barra: el defensor es apartado y la puerta se abre a la fuerza. */
    private void attackerWins() {
        UUID def = getDefender().orElse(null);
        UUID att = getAttacker().orElse(null);
        Player defender = def == null ? null : this.level().getPlayerByUUID(def);
        Player attacker = att == null ? null : this.level().getPlayerByUUID(att);
        if (def != null) releasePlayer(def, cooldownTicks());
        if (att != null) releasePlayer(att, 0L);
        this.entityData.set(DEFENDER, Optional.empty());
        this.entityData.set(ATTACKER, Optional.empty());
        this.entityData.set(PROGRESS, 0.5F);
        this.entityData.set(UNLOCKED, true);
        setOpen(true);
        if (attacker != null) attacker.displayClientMessage(Component.translatable("message.hiddendoors.attacker_won").withStyle(ChatFormatting.GREEN), true);
        if (defender != null) DoorActions.message(defender, "message.hiddendoors.defender_lost");
    }

    private void releasePlayer(UUID id, long cooldown) {
        if (cooldown > 0L) cooldowns.put(id, this.level().getGameTime() + cooldown);
        Player p = this.level().getPlayerByUUID(id);
        if (p instanceof ServerPlayer sp) DoorActions.runCommand(DoorConfig.STOP_EMOTE_COMMAND.get(), sp);
    }

    private void releaseAll(long cooldown) {
        getDefender().ifPresent(id -> releasePlayer(id, cooldown));
        getAttacker().ifPresent(id -> releasePlayer(id, cooldown));
        this.entityData.set(DEFENDER, Optional.empty());
        this.entityData.set(ATTACKER, Optional.empty());
        this.entityData.set(PROGRESS, 0.5F);
    }

    // ------------------------------------------------------------ animacion

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<>(this, "door", 0, this::predicate)
                .triggerableAnim("open", OPEN_ANIM)
                .triggerableAnim("close", CLOSE_ANIM));
    }

    private PlayState predicate(AnimationState<HiddenDoorEntity> state) {
        return state.setAndContinue(isOpen() ? OPENED : CLOSED);
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return cache;
    }
}
