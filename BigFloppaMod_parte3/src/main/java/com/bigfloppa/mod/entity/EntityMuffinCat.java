package com.bigfloppa.mod.entity;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.item.EntityXPOrb;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.potion.Potion;
import net.minecraft.potion.PotionEffect;
import net.minecraft.util.DamageSource;
import net.minecraft.world.World;

import com.bigfloppa.mod.FloppaMod;

/** Jefe del castillo, o gatito temporal invocado con el Cake Staff. */
public class EntityMuffinCat extends EntityBrain {

    private static final double HEALTH = 1700, DAMAGE = 22;
    private static final int MAX_HEALS = 3;
    private static final float HEAL_PER_CAKE = 250F;
    private static final int DEATH_TICKS = 50;
    private static final int TRAP_TICKS = 160;

    private int life; // solo invocados

    private int move; // ataque en curso, 0 si ninguno
    private int tick;
    private int length;
    private int rest;
    private int heals;
    private int healCooldown;
    private int seeking; // ticks buscando un pastel
    private boolean landed, struck;
    private double aimX, aimZ;
    private final List<EntityHealCake> cakes = new ArrayList<EntityHealCake>();
    private EntityHealCake meal;
    private final List<double[]> traps = new ArrayList<double[]>(); // x, y, z, ticks

    public EntityMuffinCat(World world) {
        super(world);
        setSize(1.8F, 2.0F);
        experienceValue = 700;
    }

    @Override
    protected void entityInit() {
        super.entityInit();
        dataWatcher.addObject(19, Byte.valueOf((byte) 0)); // fase
        dataWatcher.addObject(20, Byte.valueOf((byte) 0)); // invocado
    }

    @Override
    protected void applyEntityAttributes() {
        super.applyEntityAttributes();
        stats(HEALTH, DAMAGE);
        getEntityAttribute(SharedMonsterAttributes.knockbackResistance).setBaseValue(0.9D);
    }

    public boolean isSummon() {
        return dataWatcher.getWatchableObjectByte(20) == 1;
    }

    /** Fase mas alta alcanzada: el pastel roto no se repara al curarse. */
    public int stage() {
        return dataWatcher.getWatchableObjectByte(19);
    }

    @Override
    public boolean isBoss() {
        return !isSummon();
    }

    public void summonFor(EntityPlayer player) {
        dataWatcher.updateObject(20, Byte.valueOf((byte) 1));
        setOwnerPlayer(player);
        life = 20 * 120;
        resize(0.7F, 0.8F);
        stats(30, 4);
        setHealth(30);
        experienceValue = 0;
    }

    public boolean isSummonedBy(EntityPlayer player) {
        return isSummon() && player.getUniqueID().toString().equals(func_152113_b());
    }

    @Override
    public void onUpdate() {
        super.onUpdate();
        if (isSummon()) {
            if (width > 1) resize(0.7F, 0.8F);
            if (!worldObj.isRemote && --life <= 0) setDead();
        }
    }

    @Override
    protected String voice() {
        return "muffin";
    }

    /** Solo lo usan los gatitos del baston. */
    @Override
    protected int useSpecial(EntityLivingBase target) {
        animate(SHOOT);
        worldObj.spawnEntityInWorld(new EntityCake(worldObj, this, target, 0));
        sound("floppamod:muffin.throw", 1.0F);
        return 40;
    }

    // ---- combate del jefe ----

    @Override
    protected boolean fight(EntityLivingBase target) {
        if (rest > 0) rest--;
        if (healCooldown > 0) healCooldown--;
        tickTraps();

        if (move != 0) {
            runMove(target);
            return true;
        }
        if (phase() > stage()) {
            dataWatcher.updateObject(19, Byte.valueOf((byte) phase()));
            endHealing();
            start(PHASE, 30);
            sound("floppamod:muffin.hurt", 0.6F);
            particles("largeexplode", posX, posY + 1.0D, posZ, 6, 1.0D, 0);
            particles("snowballpoof", posX, posY + 1.0D, posZ, 60, 2.0D, 0.1D);
            return true;
        }
        if (seeking > 0) {
            walkToCake();
            return true;
        }
        if (target == null) return true;
        getLookHelper().setLookPositionWithEntity(target, 30, 30);
        if (stage() < 2 && heals < MAX_HEALS && healCooldown == 0 && getHealth() < getMaxHealth() * 0.55F) {
            placeCakes();
            return true;
        }
        if (rest == 0) {
            begin(choose(getDistanceToEntity(target)));
            return true;
        }
        if (ticksExisted % 5 == 0) {
            getNavigator().tryMoveToEntityLiving(target, (getDistanceToEntity(target) > 6 ? 1.3D : 0.9D) + stage() * 0.15D);
        }
        return true;
    }

    private int choose(double distance) {
        int roll = rand.nextInt(12);
        if (stage() >= 1) {
            if (distance < 5.5D && roll < 3) return CREAM;
            if (roll == 3 || roll == 4) return ROLL;
            if (roll == 5) return TRAP;
            if (roll == 6 && minisAlive() == 0) return SUMMON;
        }
        if (distance < 3.8D) return BITE;
        return roll < 8 ? HOP : RAIN;
    }

    private void start(int action, int ticks) {
        move = action;
        length = ticks;
        tick = 0;
        landed = false;
        struck = false;
        getNavigator().clearPathEntity();
        animate(action);
    }

    private void begin(int action) {
        int ticks = action == BITE ? 20 : action == RAIN ? 50 : action == ROLL ? 55 : action == TRAP ? 36 : 40;
        start(action, ticks);
        sound("floppamod:muffin.meow", action == BITE ? 1.3F : 0.7F);
    }

    private void runMove(EntityLivingBase target) {
        tick++;
        getNavigator().clearPathEntity();
        switch (move) {
            case BITE:
                if (tick < 9) face(target);
                if (tick == 9) bite();
                break;
            case HOP:
                jump(target);
                break;
            case RAIN:
                face(target);
                if (tick < 18) particles("snowballpoof", posX, posY + 2.5D, posZ, 6, 0.6D, 0);
                if (tick >= 18 && tick <= 42 && tick % (stage() >= 2 ? 3 : 5) == 0) rain(target);
                break;
            case ROLL:
                roll(target);
                break;
            case CREAM:
                if (tick < 24) {
                    if (tick % 4 == 0) ring("snowballpoof", 6.0D); // avisa el alcance
                } else if (tick == 24) {
                    sound("random.explode", 1.6F);
                    ring("snowballpoof", 2.0D);
                    ring("snowballpoof", 4.0D);
                    ring("explode", 6.0D);
                    hitAround(6.0D, 1.2F, 1.2D);
                }
                break;
            case TRAP:
                if (tick < 18) face(target);
                if (tick == 18 && target != null) throwCream(target);
                break;
            case SUMMON:
                if (tick < 25 && tick % 4 == 0) particles("note", posX, posY + 2.0D, posZ, 10, 1.5D, 1.0D);
                if (tick == 25) summonMinis(target);
                break;
            case EAT:
                eat();
                break;
            default:
                break;
        }
        if (move != 0 && tick >= length) finish();
    }

    private void finish() {
        if (move != PHASE) rest = Math.max(5, 22 - stage() * 8);
        // en la ultima fase encadena ataques
        if (stage() >= 2 && (move == HOP || move == ROLL) && rand.nextBoolean()) rest = 3;
        move = 0;
        stopAnimation();
    }

    private float power() {
        return (float) getEntityAttribute(SharedMonsterAttributes.attackDamage).getAttributeValue();
    }

    private void hitAround(double radius, float factor, double push) {
        for (Object o : worldObj.getEntitiesWithinAABB(EntityPlayer.class, boundingBox.expand(radius, 1.5D, radius))) {
            EntityPlayer p = (EntityPlayer) o;
            if (getDistanceToEntity(p) <= radius) strike(p, power() * factor, push);
        }
    }

    private void bite() {
        swingItem();
        for (Object o : worldObj.getEntitiesWithinAABB(EntityPlayer.class, boundingBox.expand(1.8, 0.5, 1.8))) {
            strike((EntityPlayer) o, power(), 0.5D);
        }
        particles("crit", posX, posY + 1.0D, posZ, 14, 1.2D, 0.1D);
    }

    private void jump(EntityLivingBase target) {
        if (tick < 14) {
            face(target);
            if (target != null) {
                aimX = target.posX;
                aimZ = target.posZ;
            }
        } else if (tick == 14) {
            motionX = Math.max(-1.0D, Math.min(1.0D, (aimX - posX) * 0.11D));
            motionZ = Math.max(-1.0D, Math.min(1.0D, (aimZ - posZ) * 0.11D));
            motionY = 0.65D;
            velocityChanged = true;
        } else if (!landed && tick > 18 && (onGround || tick >= length - 5)) {
            landed = true;
            sound("random.explode", 1.5F);
            ring("snowballpoof", 3.5D);
            ring("explode", 2.5D);
            hitAround(3.5D, 1.2F, 0.9D);
        }
    }

    private void roll(EntityLivingBase target) {
        if (tick < 18) {
            face(target);
            if (target != null) {
                double[] dir = towards(target.posX, target.posZ);
                aimX = dir[0];
                aimZ = dir[1];
            }
        } else if (tick < 40 && !(tick > 22 && isCollidedHorizontally)) {
            // la direccion queda fija: se puede esquivar
            turn(aimX, aimZ);
            motionX = aimX * 0.8D;
            motionZ = aimZ * 0.8D;
            particles("snowballpoof", posX, posY + 0.2D, posZ, 4, 0.6D, 0);
            if (!struck) {
                List<?> hit = worldObj.getEntitiesWithinAABB(EntityPlayer.class, boundingBox.expand(0.5, 0.3, 0.5));
                for (Object o : hit) {
                    struck = true;
                    strike((EntityPlayer) o, power() * 1.3F, 1.2D);
                }
            }
        } else {
            motionX *= 0.5D;
            motionZ *= 0.5D;
        }
    }

    private void rain(EntityLivingBase target) {
        if (target == null) return;
        double x = target.posX + rand.nextGaussian() * 3, z = target.posZ + rand.nextGaussian() * 3;
        particles("reddust", x, target.posY + 0.1D, z, 12, 0.5D, 0); // marca donde va a caer
        worldObj.spawnEntityInWorld(new EntityCakeLob(worldObj, this, x, target.posY, z, power() * 0.8F));
        sound("floppamod:muffin.throw", 1.0F);
    }

    private void throwCream(EntityLivingBase target) {
        for (int i = 0; i < 3 + stage(); i++) {
            double x = target.posX + (i == 0 ? 0 : rand.nextInt(11) - 5);
            double z = target.posZ + (i == 0 ? 0 : rand.nextInt(11) - 5);
            worldObj.spawnEntityInWorld(new EntityCreamLob(worldObj, this, x, target.posY, z));
        }
        sound("floppamod:muffin.throw", 0.8F);
    }

    /** Zona pegajosa temporal: solo particulas, no cambia ningun bloque ni se guarda. */
    public void addTrap(double x, double y, double z) {
        if (traps.size() < 12) traps.add(new double[] { x, y, z, TRAP_TICKS });
    }

    private void tickTraps() {
        for (Iterator<double[]> it = traps.iterator(); it.hasNext();) {
            double[] t = it.next();
            if (--t[3] <= 0) {
                it.remove();
                continue;
            }
            if (ticksExisted % 5 != 0) continue;
            particles("snowballpoof", t[0], t[1] + 0.1D, t[2], 10, 0.9D, 0);
            for (Object o : worldObj.playerEntities) {
                EntityPlayer p = (EntityPlayer) o;
                if (!p.capabilities.disableDamage && p.getDistanceSq(t[0], t[1], t[2]) < 4.0D) {
                    p.addPotionEffect(new PotionEffect(Potion.moveSlowdown.id, 40, 2));
                }
            }
        }
    }

    private int minisAlive() {
        return worldObj.getEntitiesWithinAABB(EntityMiniMuffin.class, boundingBox.expand(48, 8, 48)).size();
    }

    private void summonMinis(EntityLivingBase target) {
        for (int i = minisAlive(); i < 2 + stage(); i++) {
            EntityMiniMuffin mini = new EntityMiniMuffin(worldObj);
            for (int attempt = 0; attempt < 10; attempt++) {
                mini.setLocationAndAngles(posX + rand.nextInt(9) - 4, posY, posZ + rand.nextInt(9) - 4, 0, 0);
                if (worldObj.getCollidingBoundingBoxes(mini, mini.boundingBox).isEmpty()) {
                    if (target != null) mini.setAttackTarget(target);
                    worldObj.spawnEntityInWorld(mini);
                    particles("explode", mini.posX, mini.posY + 0.5D, mini.posZ, 8, 0.3D, 0);
                    break;
                }
            }
        }
    }

    // ---- curacion comiendo pasteles ----

    /** Tres pasteles en posiciones fijas alrededor del centro de la arena. */
    private void placeCakes() {
        removeCakes();
        int[][] spots = { { -14, -10 }, { 14, -10 }, { -14, 10 }, { 14, 10 } };
        int skip = rand.nextInt(4);
        for (int i = 0; i < 4; i++) {
            if (i == skip) continue;
            // sin arena (invocado por comando) se ponen mas cerca
            double scale = arenaX == 0 ? 0.5D : 1.0D;
            EntityHealCake cake = new EntityHealCake(worldObj);
            cake.setLocationAndAngles(homeX + spots[i][0] * scale, homeY, homeZ + spots[i][1] * scale, 0, 0);
            worldObj.spawnEntityInWorld(cake);
            particles("happyVillager", cake.posX, cake.posY + 1.0D, cake.posZ, 30, 0.7D, 0);
            cakes.add(cake);
        }
        heals++;
        seeking = 300;
        meal = null;
        sound("floppamod:muffin.meow", 1.5F);
    }

    private EntityHealCake nearestCake() {
        EntityHealCake best = null;
        for (EntityHealCake cake : cakes) {
            if (!cake.isEntityAlive()) continue;
            if (best == null || getDistanceSqToEntity(cake) < getDistanceSqToEntity(best)) best = cake;
        }
        return best;
    }

    private void walkToCake() {
        seeking--;
        if (meal == null || !meal.isEntityAlive()) meal = nearestCake();
        if (meal == null || seeking <= 0) {
            endHealing(); // destruyeron todos o no pudo llegar
            return;
        }
        if (getDistanceSqToEntity(meal) < 5.0D) {
            turn(meal.posX - posX, meal.posZ - posZ);
            start(EAT, 60);
        } else if (ticksExisted % 5 == 0) {
            getNavigator().tryMoveToXYZ(meal.posX, meal.posY, meal.posZ, 1.4D);
        }
    }

    private void eat() {
        motionX = 0;
        motionZ = 0;
        if (meal == null || !meal.isEntityAlive()) {
            move = 0; // le destruyeron el pastel: busca otro
            stopAnimation();
            meal = null;
            return;
        }
        if (tick % 8 == 0) particles("happyVillager", meal.posX, meal.posY + 0.8D, meal.posZ, 8, 0.5D, 0);
        if (tick == 45) {
            meal.setDead();
            heal(HEAL_PER_CAKE);
            particles("heart", posX, posY + 2.2D, posZ, 10, 1.0D, 0);
            endHealing();
        }
    }

    private void removeCakes() {
        for (EntityHealCake cake : cakes) cake.setDead();
        cakes.clear();
        meal = null;
    }

    private void endHealing() {
        if (cakes.isEmpty()) return;
        removeCakes();
        seeking = 0;
        healCooldown = 700;
    }

    @Override
    public boolean attackEntityFrom(DamageSource source, float amount) {
        // inmune a sus propios pasteles
        if (source.getEntity() == this) return false;
        return super.attackEntityFrom(source, amount);
    }

    // ---- muerte ----

    @Override
    protected void onDeathUpdate() {
        if (isSummon()) {
            super.onDeathUpdate();
            return;
        }
        deathTime++;
        if (worldObj.isRemote) return;
        removeCakes();
        traps.clear();
        if (deathTime % 8 == 0) particles("snowballpoof", posX, posY + 1, posZ, 40, 1.5D, 0.1D);
        if (deathTime >= DEATH_TICKS) {
            dropItem(FloppaMod.staff, 1);
            int xp = experienceValue;
            while (xp > 0) {
                int part = EntityXPOrb.getXPSplit(xp);
                xp -= part;
                worldObj.spawnEntityInWorld(new EntityXPOrb(worldObj, posX, posY, posZ, part));
            }
            for (Object o : worldObj.getEntitiesWithinAABB(EntityMiniMuffin.class, boundingBox.expand(48, 8, 48))) {
                ((EntityMiniMuffin) o).setDead();
            }
            particles("hugeexplosion", posX, posY + 1, posZ, 1, 0, 0);
            setDead();
        }
    }

    /** El baston se entrega al terminar la animacion de derrota. */
    @Override
    protected void dropFewItems(boolean hitByPlayer, int looting) {}

    @Override
    public boolean interact(EntityPlayer player) {
        return false;
    }

    @Override
    public void writeEntityToNBT(NBTTagCompound tag) {
        super.writeEntityToNBT(tag);
        tag.setBoolean("summon", isSummon());
        tag.setInteger("life", life);
        tag.setInteger("stage", stage());
        tag.setInteger("heals", heals);
    }

    @Override
    public void readEntityFromNBT(NBTTagCompound tag) {
        super.readEntityFromNBT(tag);
        dataWatcher.updateObject(20, Byte.valueOf((byte) (tag.getBoolean("summon") ? 1 : 0)));
        dataWatcher.updateObject(19, Byte.valueOf((byte) tag.getInteger("stage")));
        life = tag.getInteger("life");
        heals = tag.getInteger("heals");
    }
}
