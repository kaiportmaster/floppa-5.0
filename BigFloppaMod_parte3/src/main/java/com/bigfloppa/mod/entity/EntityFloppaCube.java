package com.bigfloppa.mod.entity;

import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.DamageSource;
import net.minecraft.util.MathHelper;
import net.minecraft.world.World;

import com.bigfloppa.mod.FloppaMod;

public class EntityFloppaCube extends EntityBrain {

    private static final float[] SIZES = { 0.6F, 0.9F, 1.4F };
    private static final int[] DAMAGE = { 3, 6, 10 };
    private static final int HEALTH = 80;

    private static final int MAX_HEALS = 2;
    private static final float HEAL_PER_USE = 250F;
    private static final int HEAL_TICKS = 200;

    private int move; // ataque en curso, 0 si ninguno
    private int tick;
    private int length;
    private int rest;
    private int heals;
    private int healCooldown;
    private int blinkCooldown;
    private int retreat;
    private int searchDelay;
    private int bounces;
    private int airTicks;
    private float healed;
    private boolean landed;
    private double aimX, aimZ;
    private int[] device;

    public EntityFloppaCube(World world) {
        super(world);
        setSize(2.0F, 2.0F);
        experienceValue = 700;
    }

    @Override
    protected void entityInit() {
        super.entityInit();
        dataWatcher.addObject(19, Byte.valueOf((byte) 0)); // fase del jefe
        dataWatcher.addObject(20, Byte.valueOf((byte) 1)); // tamano
        dataWatcher.addObject(21, Byte.valueOf((byte) 0)); // armadura
        dataWatcher.addObject(22, Byte.valueOf((byte) 0)); // transformacion
    }

    @Override
    protected void applyEntityAttributes() {
        super.applyEntityAttributes();
        stats(1800, 22);
        getEntityAttribute(SharedMonsterAttributes.knockbackResistance).setBaseValue(0.9D);
    }

    public int sizeIndex() {
        return dataWatcher.getWatchableObjectByte(20);
    }

    public int stage() {
        return dataWatcher.getWatchableObjectByte(19);
    }

    public boolean hasArmor() {
        return dataWatcher.getWatchableObjectByte(21) == 1;
    }

    public int transformTicks() {
        return dataWatcher.getWatchableObjectByte(22);
    }

    public float scale() {
        return isTamed() ? SIZES[sizeIndex()] : 1.4F + 0.6F * stage();
    }

    private void applySize() {
        float s = scale();
        if (width != s) {
            resize(s, s);
            setPosition(posX, posY, posZ);
        }
    }

    @Override
    public void onUpdate() {
        applySize();
        super.onUpdate();
        if (!worldObj.isRemote && transformTicks() > 0) {
            dataWatcher.updateObject(22, Byte.valueOf((byte) (transformTicks() - 1)));
        }
    }

    @Override
    public void onLivingUpdate() {
        super.onLivingUpdate();
        // saltitos al moverse
        if (!worldObj.isRemote && onGround && !isSitting() && !getNavigator().noPath() && ticksExisted % 8 == 0) {
            getJumpHelper().setJumping();
        }
    }

    @Override
    protected void updateAITick() {
        if (transformTicks() > 0) {
            getNavigator().clearPathEntity();
            return;
        }
        super.updateAITick();
    }

    @Override
    protected boolean fight(EntityLivingBase target) {
        if (rest > 0) rest--;
        if (healCooldown > 0) healCooldown--;
        if (blinkCooldown > 0) blinkCooldown--;
        if (move != 0) {
            runMove(target);
            return true;
        }
        if (phase() > stage()) {
            dataWatcher.updateObject(19, Byte.valueOf((byte) phase()));
            retreat = 0;
            start(PHASE, 30);
            sound("floppamod:cube.transform", 1.2F);
            particles("largeexplode", posX, posY + 1.0D, posZ, 6, 1.0D, 0);
            return true;
        }
        if (retreat > 0) {
            walkToDevice();
            return true;
        }
        if (target == null) return true;
        getLookHelper().setLookPositionWithEntity(target, 30, 30);
        if (stage() < 2 && heals < MAX_HEALS && healCooldown == 0 && getHealth() < getMaxHealth() * 0.55F
                && findDevice(true)) {
            retreat = 200;
            return true;
        }
        if (rest == 0) {
            begin(choose(getDistanceToEntity(target)));
            return true;
        }
        if (ticksExisted % 5 == 0) getNavigator().tryMoveToEntityLiving(target, 0.9D + stage() * 0.2D);
        return true;
    }

    private int choose(double distance) {
        int roll = rand.nextInt(10);
        if (stage() >= 1) {
            if (distance < 5 && roll < 3) return WAVE;
            if (roll == 3 && blinkCooldown == 0) return BLINK;
            if (roll == 4 || roll == 5) return BOUNCES;
            if (roll == 6 && copiesAlive() == 0) return DIVIDE;
        }
        return distance > 6 && rand.nextBoolean() ? ORB : HOP;
    }

    private void start(int action, int ticks) {
        move = action;
        length = ticks;
        tick = 0;
        airTicks = 0;
        landed = false;
        getNavigator().clearPathEntity();
        animate(action);
    }

    private void begin(int action) {
        int ticks = action == HOP ? 40 : action == ORB ? 30 : action == BOUNCES ? 110 : action == BLINK ? 30 : 40;
        start(action, ticks);
        if (action == BOUNCES) bounces = 3 + stage();
    }

    private void runMove(EntityLivingBase target) {
        tick++;
        getNavigator().clearPathEntity();
        switch (move) {
            case HOP:
                if (tick < 12) {
                    face(target);
                    aim(target);
                } else if (tick == 12) {
                    launch(0.65D);
                } else if (!landed && tick > 16 && (onGround || tick >= length - 6)) {
                    landed = true;
                    land(3.5D, 22 + stage() * 5);
                }
                break;
            case BOUNCES:
                bounce(target);
                break;
            case ORB:
                if (tick < 18) {
                    face(target);
                    if (tick % 3 == 0) particles("witchMagic", posX, posY + height / 2, posZ, 12, 1.0D, 0);
                } else if (tick == 18 && target != null) {
                    worldObj.spawnEntityInWorld(new EntityCubeShot(worldObj, this, target, 20 + stage() * 5));
                    sound("floppamod:cube.energy", 1.0F);
                }
                break;
            case BLINK:
                if (tick < 15) particles("portal", posX, posY + height / 2, posZ, 15, 1.0D, 0.3D);
                if (tick == 15) blink(target);
                break;
            case WAVE:
                if (tick < 22) {
                    if (tick % 4 == 0) ring("witchMagic", 5.5D); // avisa el alcance
                } else if (tick == 22) {
                    sound("floppamod:cube.energy", 0.6F);
                    ring("largeexplode", 3.0D);
                    ring("explode", 5.5D);
                    hitAround(5.5D, 26 + stage() * 6, 1.1D);
                }
                break;
            case DIVIDE:
                if (tick < 25 && tick % 4 == 0) particles("portal", posX, posY + height / 2, posZ, 20, 1.5D, 0.4D);
                if (tick == 25) divide(target);
                break;
            case HEAL:
                healTick();
                break;
            default:
                break;
        }
        if (move != 0 && tick >= length) finish();
    }

    private void finish() {
        if (move == HEAL) removeGuardian();
        if (move != PHASE) rest = Math.max(6, 24 - stage() * 8);
        move = 0;
        stopAnimation();
    }

    private void aim(EntityLivingBase target) {
        if (target == null) return;
        aimX = target.posX;
        aimZ = target.posZ;
    }

    private void launch(double up) {
        motionX = Math.max(-1.0D, Math.min(1.0D, (aimX - posX) * 0.11D));
        motionZ = Math.max(-1.0D, Math.min(1.0D, (aimZ - posZ) * 0.11D));
        motionY = up;
        velocityChanged = true;
    }

    /** Varios saltos seguidos; el ultimo cae mas fuerte. */
    private void bounce(EntityLivingBase target) {
        airTicks++;
        if (tick < 10) {
            aim(target);
            return;
        }
        if ((onGround && airTicks > 6) || airTicks > 30) {
            if (landed) {
                bounces--;
                boolean last = bounces <= 0;
                land(last ? 4.5D : 2.5D, (last ? 30 : 14) + stage() * 4);
                if (last) {
                    finish();
                    return;
                }
            }
            landed = true;
            aim(target);
            if (target != null && bounces > 1) {
                aimX += rand.nextInt(7) - 3;
                aimZ += rand.nextInt(7) - 3;
            }
            launch(bounces == 1 ? 0.8D : 0.5D);
            airTicks = 0;
        }
    }

    private void land(double radius, float damage) {
        sound("random.explode", 1.4F);
        ring("explode", radius);
        hitAround(radius, damage, 0.8D);
    }

    private void hitAround(double radius, float damage, double push) {
        for (Object o : worldObj.getEntitiesWithinAABB(EntityPlayer.class, boundingBox.expand(radius, 1.5D, radius))) {
            EntityPlayer p = (EntityPlayer) o;
            if (getDistanceToEntity(p) <= radius) strike(p, damage, push);
        }
    }

    /** Aparece junto al jugador solo en un hueco con suelo y dentro de la arena. */
    private void blink(EntityLivingBase target) {
        if (target == null) return;
        double oldX = posX, oldY = posY, oldZ = posZ;
        for (int attempt = 0; attempt < 20; attempt++) {
            double angle = rand.nextDouble() * Math.PI * 2;
            double x = target.posX + Math.cos(angle) * 3.5D, z = target.posZ + Math.sin(angle) * 3.5D;
            if (outsideArena(x, z, -2)) {
                continue;
            }
            setPosition(x, target.posY, z);
            boolean floor = worldObj.getBlock(MathHelper.floor_double(x), MathHelper.floor_double(target.posY) - 1,
                    MathHelper.floor_double(z)).getMaterial().isSolid();
            if (floor && worldObj.getCollidingBoundingBoxes(this, boundingBox).isEmpty()) {
                setPositionAndUpdate(x, target.posY, z);
                blinkCooldown = 120 - stage() * 30;
                sound("floppamod:cube.teleport", 1.0F);
                particles("portal", x, posY + height / 2, z, 30, 1.0D, 0.3D);
                return;
            }
            setPosition(oldX, oldY, oldZ);
        }
    }

    private int copiesAlive() {
        return worldObj.getEntitiesWithinAABB(EntityCubeCopy.class, boundingBox.expand(48, 8, 48)).size();
    }

    private void divide(EntityLivingBase target) {
        for (int i = 0; i < 2 + stage(); i++) {
            EntityCubeCopy copy = new EntityCubeCopy(worldObj);
            for (int attempt = 0; attempt < 10; attempt++) {
                copy.setLocationAndAngles(posX + rand.nextInt(9) - 4, posY, posZ + rand.nextInt(9) - 4, 0, 0);
                if (worldObj.getCollidingBoundingBoxes(copy, copy.boundingBox).isEmpty()) {
                    if (target != null) copy.setAttackTarget(target);
                    worldObj.spawnEntityInWorld(copy);
                    particles("witchMagic", copy.posX, copy.posY + 0.5D, copy.posZ, 15, 0.5D, 0);
                    break;
                }
            }
        }
    }

    // ---- curacion con el dispositivo de energia ----

    private boolean active(int[] at) {
        return worldObj.getBlock(at[0], at[1], at[2]) == FloppaMod.energyDevice
                && worldObj.getBlockMetadata(at[0], at[1], at[2]) == 0;
    }

    private boolean findDevice(boolean onlyActive) {
        if (onlyActive && device != null && active(device)) return true;
        if (searchDelay > 0) {
            searchDelay--;
            return false;
        }
        searchDelay = 40;
        int bx = MathHelper.floor_double(posX), by = MathHelper.floor_double(boundingBox.minY),
                bz = MathHelper.floor_double(posZ);
        for (int x = -30; x <= 30; x++) {
            for (int z = -30; z <= 30; z++) {
                for (int y = -2; y <= 3; y++) {
                    int[] at = { bx + x, by + y, bz + z };
                    if (worldObj.getBlock(at[0], at[1], at[2]) != FloppaMod.energyDevice) continue;
                    if (onlyActive && !active(at)) continue;
                    device = at;
                    return true;
                }
            }
        }
        return false;
    }

    private void walkToDevice() {
        retreat--;
        if (device == null || !active(device)) {
            retreat = 0;
            return;
        }
        double x = device[0] + 0.5D, y = device[1], z = device[2] + 0.5D;
        if (getDistanceSq(x, y, z) < 12.0D) {
            retreat = 0;
            healed = 0;
            heals++;
            healCooldown = 600;
            start(HEAL, HEAL_TICKS);
            summonGuardian(getAttackTarget());
        } else {
            if (ticksExisted % 5 == 0) getNavigator().tryMoveToXYZ(x, y, z, 1.4D);
            if (retreat == 0) healCooldown = 200;
        }
    }

    private void healTick() {
        motionX = 0;
        motionZ = 0;
        if (!active(device) || worldObj.getClosestPlayerToEntity(this, 32) == null) {
            sound("floppamod:cube.hurt", 1.2F);
            finish();
            return;
        }
        if (tick % 90 == 0) animate(HEAL);
        if (tick > 15) {
            float amount = Math.min(HEAL_PER_USE - healed, HEAL_PER_USE / (HEAL_TICKS - 20F));
            heal(amount);
            healed += amount;
        }
        if (tick % 3 == 0) {
            // rayo de energia del dispositivo al cubo
            for (int i = 0; i <= 8; i++) {
                double t = i / 8D;
                particles("happyVillager", device[0] + 0.5D + (posX - device[0] - 0.5D) * t,
                        device[1] + 1 + (posY + height / 2 - device[1] - 1) * t,
                        device[2] + 0.5D + (posZ - device[2] - 0.5D) * t, 1, 0.05D, 0);
            }
        }
    }

    @Override
    protected String voice() {
        return "cube";
    }

    /** Solo lo usa el companero; el jefe pelea en fight(). */
    @Override
    protected int useSpecial(EntityLivingBase target) {
        leapAt(target, 0.5D);
        return 60;
    }

    @Override
    public boolean attackEntityFrom(DamageSource source, float amount) {
        if (transformTicks() > 0) return false;
        if (hasArmor()) amount *= 0.5F;
        return super.attackEntityFrom(source, amount);
    }

    /** Al "morir" como jefe se convierte en companero. */
    @Override
    protected void damageEntity(DamageSource source, float amount) {
        super.damageEntity(source, amount);
        if (worldObj.isRemote || isTamed() || getHealth() > 0) return;
        EntityPlayer player = source.getEntity() instanceof EntityPlayer ? (EntityPlayer) source.getEntity()
                : worldObj.getClosestPlayerToEntity(this, 48);
        if (player == null) return;
        setOwnerPlayer(player);
        move = 0;
        retreat = 0;
        stopAnimation();
        removeGuardian();
        for (Object o : worldObj.getEntitiesWithinAABB(EntityCubeCopy.class, boundingBox.expand(48, 8, 48))) {
            ((EntityCubeCopy) o).setDead();
        }
        dataWatcher.updateObject(22, Byte.valueOf((byte) 60));
        stats(HEALTH, DAMAGE[1]);
        setHealth(HEALTH);
        setAttackTarget(null);
        worldObj.playSoundAtEntity(this, "floppamod:cube.transform", 1.0F, 1.0F);
    }

    @Override
    public boolean interact(EntityPlayer player) {
        if (!isTamed() || transformTicks() > 0 || player != ownerPlayer()) return false;
        if (worldObj.isRemote) return true;
        ItemStack held = player.getCurrentEquippedItem();
        if (held != null && getHealth() < getMaxHealth()
                && (held.getItem() == Items.fish || held.getItem() == Items.cooked_fished)) {
            heal(15.0F);
            if (!player.capabilities.isCreativeMode && --held.stackSize <= 0) {
                player.inventory.setInventorySlotContents(player.inventory.currentItem, null);
            }
        } else if (held != null && held.getItem() == FloppaMod.cubeArmor && !hasArmor()) {
            dataWatcher.updateObject(21, Byte.valueOf((byte) 1));
            if (!player.capabilities.isCreativeMode) {
                player.inventory.setInventorySlotContents(player.inventory.currentItem, null);
            }
        } else if (player.isSneaking()) {
            int next = (sizeIndex() + 1) % 3;
            dataWatcher.updateObject(20, Byte.valueOf((byte) next));
            getEntityAttribute(SharedMonsterAttributes.attackDamage).setBaseValue(DAMAGE[next]);
        } else {
            setSitting(!isSitting());
        }
        return true;
    }

    @Override
    protected void dropFewItems(boolean hitByPlayer, int looting) {
        if (hasArmor()) dropItem(FloppaMod.cubeArmor, 1);
    }

    @Override
    public void writeEntityToNBT(NBTTagCompound tag) {
        super.writeEntityToNBT(tag);
        tag.setByte("size", (byte) sizeIndex());
        tag.setByte("stage", (byte) stage());
        tag.setInteger("heals", heals);
        tag.setBoolean("armor", hasArmor());
    }

    @Override
    public void readEntityFromNBT(NBTTagCompound tag) {
        super.readEntityFromNBT(tag);
        dataWatcher.updateObject(19, Byte.valueOf(tag.getByte("stage")));
        heals = tag.getInteger("heals");
        dataWatcher.updateObject(20, Byte.valueOf(tag.getByte("size")));
        dataWatcher.updateObject(21, Byte.valueOf((byte) (tag.getBoolean("armor") ? 1 : 0)));
    }
}
