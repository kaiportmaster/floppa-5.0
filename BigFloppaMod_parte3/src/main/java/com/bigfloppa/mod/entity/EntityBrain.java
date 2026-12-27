package com.bigfloppa.mod.entity;

import java.util.List;

import net.minecraft.entity.EntityAgeable;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.boss.IBossDisplayData;
import net.minecraft.entity.monster.IMob;
import net.minecraft.entity.passive.EntityTameable;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.DamageSource;
import net.minecraft.util.MathHelper;
import net.minecraft.world.World;
import net.minecraft.world.WorldServer;

/** Base comun: sin domar es un jefe, domado protege a su dueno. */
public abstract class EntityBrain extends EntityTameable implements IBossDisplayData {

    public static final int CLAW = 1, JUMP = 2, CHARGE = 3, ROAR = 4, SHOOT = 5, BOUNCE = 6;
    // ataques de Big Floppa
    public static final int SWIPE = 7, DOUBLE = 8, POUNCE = 9, DASH = 10, HOWL = 11, SLAM = 12, SUMMON = 13, HEAL = 14,
            PHASE = 15;
    // ataques de Floppa Cube
    public static final int HOP = 16, ORB = 17, BOUNCES = 18, BLINK = 19, WAVE = 20, DIVIDE = 21;
    // ataques de Muffin Cat
    public static final int BITE = 22, RAIN = 23, ROLL = 24, CREAM = 25, TRAP = 26, EAT = 27;
    private static final int[] DURATION = { 0, 10, 20, 20, 30, 15, 50, 16, 28, 40, 45, 36, 40, 40, 100, 30, 40, 30, 110, 30, 40, 40, 20, 50, 55, 40, 36, 60 };

    protected int attackDelay;
    protected int special = 60;
    protected double homeX, homeY, homeZ;
    protected boolean hasHome;
    protected int arenaX, arenaZ; // medio ancho y medio largo de la arena; 0 = sin arena
    private EntityFloppaMinecraft guardian;

    public EntityBrain(World world) {
        super(world);
        getNavigator().setAvoidsWater(true);
        func_110163_bv();
    }

    @Override
    protected void entityInit() {
        super.entityInit();
        dataWatcher.addObject(23, Byte.valueOf((byte) 0)); // animacion
        dataWatcher.addObject(24, Byte.valueOf((byte) 0)); // ticks que le quedan
    }

    protected void animate(int action) {
        dataWatcher.updateObject(23, Byte.valueOf((byte) action));
        dataWatcher.updateObject(24, Byte.valueOf((byte) DURATION[action]));
    }

    protected void stopAnimation() {
        dataWatcher.updateObject(24, Byte.valueOf((byte) 0));
    }

    /** Un jefe con combate propio devuelve true y reemplaza el ataque comun. */
    protected boolean fight(EntityLivingBase target) {
        return false;
    }

    public int action() {
        return dataWatcher.getWatchableObjectByte(24) > 0 ? dataWatcher.getWatchableObjectByte(23) : 0;
    }

    /** De 0 a 1 mientras dura la animacion actual. */
    public float actionProgress(float partialTicks) {
        int action = action();
        if (action == 0) return 0;
        float left = dataWatcher.getWatchableObjectByte(24) - partialTicks;
        return Math.max(0F, Math.min(1F, 1F - left / DURATION[action]));
    }

    @Override
    public void onUpdate() {
        super.onUpdate();
        if (worldObj.isRemote) return;
        int left = dataWatcher.getWatchableObjectByte(24);
        if (left > 0) dataWatcher.updateObject(24, Byte.valueOf((byte) (left - 1)));
        // los companeros domados recuperan vida poco a poco
        if (isTamed() && isEntityAlive() && ticksExisted % 60 == 0) heal(1.0F);
    }

    @Override
    public boolean isBreedingItem(net.minecraft.item.ItemStack stack) {
        return false;
    }

    @Override
    protected void applyEntityAttributes() {
        super.applyEntityAttributes();
        getAttributeMap().registerAttribute(SharedMonsterAttributes.attackDamage);
        getEntityAttribute(SharedMonsterAttributes.movementSpeed).setBaseValue(0.3D);
        getEntityAttribute(SharedMonsterAttributes.followRange).setBaseValue(32D);
    }

    protected void stats(double health, double damage) {
        getEntityAttribute(SharedMonsterAttributes.maxHealth).setBaseValue(health);
        getEntityAttribute(SharedMonsterAttributes.attackDamage).setBaseValue(damage);
    }

    /** EntityAgeable solo aplica el primer setSize; esto aplica los cambios posteriores. */
    protected void resize(float w, float h) {
        setSize(w, h);
        setScaleForAge(false);
    }

    @Override
    public boolean isAIEnabled() {
        return true;
    }

    @Override
    protected boolean canDespawn() {
        return false;
    }

    @Override
    public EntityAgeable createChild(EntityAgeable other) {
        return null;
    }

    @Override
    protected void fall(float distance) {}

    public boolean isHealing() {
        return action() == HEAL;
    }

    // ---- guardian de la curacion (Big Floppa y Floppa Cube) ----

    public boolean guardianAlive() {
        return guardian != null && guardian.isEntityAlive();
    }

    /** Un solo soldado con espada por cada curacion. */
    protected void summonGuardian(EntityLivingBase target) {
        removeGuardian();
        EntityFloppaMinecraft mob = new EntityFloppaMinecraft(worldObj);
        mob.setLocationAndAngles(posX, posY, posZ, 0, 0);
        for (int attempt = 0; attempt < 12; attempt++) {
            double angle = rand.nextDouble() * Math.PI * 2, r = width / 2 + 1.5D;
            mob.setPosition(posX + Math.cos(angle) * r, posY, posZ + Math.sin(angle) * r);
            if (worldObj.getCollidingBoundingBoxes(mob, mob.boundingBox).isEmpty()) break;
            mob.setPosition(posX, posY, posZ);
        }
        mob.equip(false);
        mob.setGuardianOf(this);
        if (target != null) mob.setAttackTarget(target);
        worldObj.spawnEntityInWorld(mob);
        guardian = mob;
        sound("floppamod:summon", 1.0F);
        particles("witchMagic", mob.posX, mob.posY + 1, mob.posZ, 30, 0.5D, 0);
    }

    protected void removeGuardian() {
        if (guardian != null) guardian.setDead();
        guardian = null;
    }

    // ---- utilidades de combate ----

    /** Direccion horizontal unitaria hacia un punto. */
    protected double[] towards(double x, double z) {
        double dx = x - posX, dz = z - posZ;
        double d = Math.max(0.01D, Math.sqrt(dx * dx + dz * dz));
        return new double[] { dx / d, dz / d };
    }

    protected void turn(double dx, double dz) {
        rotationYaw = (float) (Math.atan2(dz, dx) * 180 / Math.PI) - 90F;
        renderYawOffset = rotationYaw;
        rotationYawHead = rotationYaw;
    }

    protected void face(EntityLivingBase target) {
        if (target != null) turn(target.posX - posX, target.posZ - posZ);
    }

    protected void strike(EntityPlayer p, float amount, double push) {
        if (p.attackEntityFrom(DamageSource.causeMobDamage(this), amount)) {
            double[] dir = towards(p.posX, p.posZ);
            p.addVelocity(dir[0] * push, 0.25D, dir[1] * push);
            p.velocityChanged = true;
        }
    }

    protected void sound(String name, float pitch) {
        worldObj.playSoundAtEntity(this, name, 1.5F, pitch);
    }

    protected void particles(String name, double x, double y, double z, int count, double spread, double speed) {
        if (worldObj instanceof WorldServer) {
            ((WorldServer) worldObj).func_147487_a(name, x, y, z, count, spread, spread * 0.4D, spread, speed);
        }
    }

    protected void ring(String name, double radius) {
        for (int i = 0; i < 24; i++) {
            double angle = i * Math.PI / 12;
            particles(name, posX + Math.cos(angle) * radius, posY + 0.2D, posZ + Math.sin(angle) * radius, 1, 0, 0);
        }
    }

    public boolean isBoss() {
        return !isTamed();
    }

    /** 0, 1 o 2 segun la vida que le queda. */
    public int phase() {
        float ratio = getHealth() / getMaxHealth();
        return ratio > 0.66F ? 0 : ratio > 0.33F ? 1 : 2;
    }

    public EntityPlayer ownerPlayer() {
        String id = func_152113_b();
        if (id == null || id.length() == 0) return null;
        for (Object o : worldObj.playerEntities) {
            EntityPlayer p = (EntityPlayer) o;
            if (p.getUniqueID().toString().equals(id)) return p;
        }
        return null;
    }

    public void setOwnerPlayer(EntityPlayer player) {
        setTamed(true);
        func_152115_b(player.getUniqueID().toString());
    }

    private boolean valid(EntityLivingBase target, EntityPlayer owner) {
        if (target == null || target == this || target == owner || !target.isEntityAlive()) return false;
        if (target instanceof EntityPlayer && ((EntityPlayer) target).capabilities.disableDamage) return false;
        if (owner != null && target instanceof EntityTameable) {
            EntityTameable t = (EntityTameable) target;
            if (t.isTamed() && func_152113_b().equals(t.func_152113_b())) return false;
        }
        return getDistanceSqToEntity(target) < 1600;
    }

    private EntityLivingBase chooseTarget(EntityPlayer owner) {
        if (isBoss()) {
            EntityPlayer p = worldObj.getClosestPlayerToEntity(this, 36);
            if (valid(p, null) && !outsideArena(p.posX, p.posZ, 2) && canEntityBeSeen(p)) return p;
            EntityLivingBase old = getAttackTarget();
            return valid(old, null) && !outsideArena(old.posX, old.posZ, 2) ? old : null;
        }
        if (owner == null) return null;
        if (valid(owner.getAITarget(), owner)) return owner.getAITarget();
        if (valid(owner.getLastAttacker(), owner)) return owner.getLastAttacker();
        if (valid(getAttackTarget(), owner)) return getAttackTarget();
        List<?> near = worldObj.getEntitiesWithinAABB(EntityLivingBase.class, owner.boundingBox.expand(10, 4, 10));
        for (Object o : near) {
            boolean hostile = o instanceof IMob || (o instanceof EntityBrain && ((EntityBrain) o).isBoss());
            if (hostile && valid((EntityLivingBase) o, owner)) return (EntityLivingBase) o;
        }
        return null;
    }

    @Override
    protected void updateAITick() {
        super.updateAITick();
        if (attackDelay > 0) attackDelay--;
        if (special > 0) special--;

        if (isBoss()) {
            if (!hasHome) {
                setHome(posX, posY, posZ);
            } else if (outsideArena(posX, posZ, 0) || Math.abs(posY - homeY) > 12) {
                setPositionAndUpdate(homeX, homeY, homeZ);
            }
        } else if (isSitting()) {
            getNavigator().clearPathEntity();
            setAttackTarget(null);
            return;
        }

        EntityPlayer owner = isBoss() ? null : ownerPlayer();
        if (owner != null && getDistanceSqToEntity(owner) > 256) {
            setPositionAndUpdate(owner.posX, owner.posY + 0.1, owner.posZ);
            getNavigator().clearPathEntity();
        }

        EntityLivingBase target = chooseTarget(owner);
        setAttackTarget(target);
        if (isBoss() && fight(target)) return;
        if (target != null) {
            getLookHelper().setLookPositionWithEntity(target, 30, 30);
            if (ticksExisted % 10 == 0) {
                getNavigator().tryMoveToEntityLiving(target, isBoss() ? 1.0D + phase() * 0.2D : 1.2D);
            }
            double reach = width / 2 + target.width / 2 + 1.0D;
            double dx = target.posX - posX, dz = target.posZ - posZ;
            if (attackDelay == 0 && dx * dx + dz * dz < reach * reach && Math.abs(target.posY - posY) < height + 1) {
                attackDelay = isBoss() ? 25 - phase() * 5 : 20;
                swingItem();
                animate(CLAW);
                attackEntityAsMob(target);
            }
            if (special == 0) special = useSpecial(target);
        } else if (owner != null && getDistanceSqToEntity(owner) > 9) {
            if (ticksExisted % 10 == 0) getNavigator().tryMoveToEntityLiving(owner, 1.2D);
        }
    }

    /** Devuelve los ticks hasta el siguiente ataque especial. */
    protected abstract int useSpecial(EntityLivingBase target);

    protected void leapAt(EntityLivingBase target, double power) {
        double dx = target.posX - posX, dz = target.posZ - posZ;
        double d = Math.max(0.1D, MathHelper.sqrt_double(dx * dx + dz * dz));
        motionX = dx / d * power;
        motionZ = dz / d * power;
        motionY = 0.5D;
        velocityChanged = true;
        animate(JUMP);
    }

    @Override
    public boolean attackEntityAsMob(net.minecraft.entity.Entity target) {
        float damage = (float) getEntityAttribute(SharedMonsterAttributes.attackDamage).getAttributeValue();
        return target.attackEntityFrom(DamageSource.causeMobDamage(this), damage);
    }

    @Override
    public boolean attackEntityFrom(DamageSource source, float amount) {
        if (isTamed() && source.getEntity() != null && source.getEntity() == ownerPlayer()) return false;
        if (source.getEntity() instanceof EntityLivingBase && isBoss()) {
            setAttackTarget((EntityLivingBase) source.getEntity());
        }
        return super.attackEntityFrom(source, amount);
    }

    /** La estructura fija el centro y el tamano de la arena de su jefe. */
    public void setArena(double x, double y, double z, int halfX, int halfZ) {
        setHome(x, y, z);
        arenaX = halfX;
        arenaZ = halfZ;
    }

    public boolean outsideArena(double x, double z, double margin) {
        if (!hasHome) return false;
        if (arenaX == 0) return (x - homeX) * (x - homeX) + (z - homeZ) * (z - homeZ) > (24 + margin) * (24 + margin);
        return Math.abs(x - homeX) > arenaX + margin || Math.abs(z - homeZ) > arenaZ + margin;
    }

    private void setHome(double x, double y, double z) {
        homeX = x;
        homeY = y;
        homeZ = z;
        hasHome = true;
    }

    @Override
    public void writeEntityToNBT(NBTTagCompound tag) {
        super.writeEntityToNBT(tag);
        tag.setBoolean("hasHome", hasHome);
        tag.setDouble("homeX", homeX);
        tag.setDouble("homeY", homeY);
        tag.setDouble("homeZ", homeZ);
        tag.setInteger("arenaX", arenaX);
        tag.setInteger("arenaZ", arenaZ);
    }

    @Override
    public void readEntityFromNBT(NBTTagCompound tag) {
        super.readEntityFromNBT(tag);
        hasHome = tag.getBoolean("hasHome");
        homeX = tag.getDouble("homeX");
        homeY = tag.getDouble("homeY");
        homeZ = tag.getDouble("homeZ");
        arenaX = tag.getInteger("arenaX");
        arenaZ = tag.getInteger("arenaZ");
    }

    /** Prefijo de los sonidos propios en sounds.json. */
    protected abstract String voice();

    @Override
    protected String getLivingSound() {
        return "floppamod:" + voice() + ".meow";
    }

    @Override
    protected String getHurtSound() {
        return "floppamod:" + voice() + ".hurt";
    }

    @Override
    protected String getDeathSound() {
        return "floppamod:" + voice() + ".death";
    }
}
