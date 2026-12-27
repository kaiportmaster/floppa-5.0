package com.bigfloppa.mod.entity;

import java.util.List;

import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.item.EntityXPOrb;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Blocks;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.potion.Potion;
import net.minecraft.potion.PotionEffect;
import net.minecraft.util.DamageSource;
import net.minecraft.util.MathHelper;
import net.minecraft.world.World;

import com.bigfloppa.mod.FloppaMod;

/** Depredador con ataques por tiempos: preparacion, impacto y recuperacion. */
public class EntityBigFloppa extends EntityBrain {

    private static final int MAX_HEALS = 2;
    private static final float HEAL_PER_USE = 225F;
    private static final int HEAL_TICKS = 200;
    private static final int DEATH_TICKS = 50;

    private int move; // ataque en curso, 0 si ninguno
    private int tick; // ticks desde que empezo
    private int length;
    private int rest; // pausa tras un ataque
    private int stage; // fase mas alta alcanzada: nunca retrocede al curarse
    private int heals;
    private int healCooldown;
    private int retreat; // ticks caminando hacia la plataforma
    private float healed;
    private boolean landed;
    private boolean struck;
    private double aimX, aimZ;
    private int[] platform;
    private int searchDelay;

    public EntityBigFloppa(World world) {
        super(world);
        setSize(1.8F, 2.4F);
        experienceValue = 500;
    }

    @Override
    protected void applyEntityAttributes() {
        super.applyEntityAttributes();
        stats(1500, 24);
        getEntityAttribute(SharedMonsterAttributes.knockbackResistance).setBaseValue(1D);
    }

    @Override
    protected String voice() {
        return "big";
    }

    /** Ya no usa los especiales comunes: todo pasa por fight(). */
    @Override
    protected int useSpecial(EntityLivingBase target) {
        return 100;
    }

    @Override
    protected boolean fight(EntityLivingBase target) {
        if (rest > 0) rest--;
        if (healCooldown > 0) healCooldown--;

        if (move != 0) {
            runMove(target);
            return true;
        }
        if (phase() > stage) {
            stage = phase();
            retreat = 0;
            start(PHASE, 30);
            sound("floppamod:big.roar", 0.8F);
            particles("largeexplode", posX, posY + 1.5D, posZ, 6, 1.0D, 0);
            return true;
        }
        if (retreat > 0) {
            walkToPlatform();
            return true;
        }
        if (target == null) return true;
        getLookHelper().setLookPositionWithEntity(target, 30, 30);

        if (wantsToHeal()) {
            retreat = 100;
            return true;
        }

        double distance = getDistanceToEntity(target);
        if (rest == 0) {
            int next = choose(distance);
            if (next != 0) {
                begin(next, target);
                return true;
            }
        }
        // persigue corriendo de lejos y se acerca caminando
        if (ticksExisted % 5 == 0) {
            double speed = (distance > 5 ? 1.35D : 0.8D) + stage * 0.15D;
            getNavigator().tryMoveToEntityLiving(target, speed);
        }
        return true;
    }

    private int choose(double distance) {
        if (distance <= 4.0D) {
            int roll = rand.nextInt(10);
            if (stage >= 1 && roll < 2) return SLAM;
            if (stage >= 1 && roll < 5) return DOUBLE;
            if (stage >= 1 && roll == 5) return HOWL;
            if (stage >= 2 && roll == 6 && soldiersAlive() < 2) return SUMMON;
            if (stage >= 1 && roll == 7) return DASH; // toma distancia y embiste
            return SWIPE;
        }
        // de lejos solo a veces, para que tambien persiga
        if (rand.nextInt(20) != 0 || distance > 20) return 0;
        if (stage >= 2 && rand.nextInt(4) == 0 && soldiersAlive() < 2) return SUMMON;
        if (stage >= 1 && rand.nextBoolean()) return DASH;
        return POUNCE;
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

    private void begin(int action, EntityLivingBase target) {
        switch (action) {
            case SWIPE:
                start(SWIPE, 16);
                break;
            case DOUBLE:
                start(DOUBLE, 28);
                break;
            case POUNCE:
                start(POUNCE, 40);
                sound("floppamod:big.meow", 0.7F);
                break;
            case DASH:
                start(DASH, 45);
                sound("floppamod:big.meow", 0.6F);
                if (getDistanceToEntity(target) < 5) {
                    // retrocede antes de embestir
                    double[] dir = towards(target.posX, target.posZ);
                    motionX = -dir[0] * 0.8D;
                    motionZ = -dir[1] * 0.8D;
                    motionY = 0.3D;
                }
                break;
            case HOWL:
                start(HOWL, 36);
                break;
            case SLAM:
                start(SLAM, 40);
                sound("floppamod:big.meow", 0.5F);
                break;
            case SUMMON:
                start(SUMMON, 40);
                break;
            default:
                break;
        }
    }

    private void runMove(EntityLivingBase target) {
        tick++;
        getNavigator().clearPathEntity();
        switch (move) {
            case SWIPE:
                if (tick < 8) face(target);
                if (tick == 8) claw(1.0F);
                break;
            case DOUBLE:
                if (tick < 8 || (tick > 12 && tick < 18)) face(target);
                if (tick == 8) claw(0.8F);
                if (tick == 13 && target != null) {
                    double[] dir = towards(target.posX, target.posZ);
                    motionX = dir[0] * 0.35D;
                    motionZ = dir[1] * 0.35D;
                }
                if (tick == 18) claw(0.8F);
                break;
            case POUNCE:
                pounce(target);
                break;
            case DASH:
                dash(target);
                break;
            case HOWL:
                if (tick == 14) howl();
                break;
            case SLAM:
                slam();
                break;
            case SUMMON:
                if (tick < 24 && tick % 4 == 0) particles("witchMagic", posX, posY + 1.5D, posZ, 15, 1.5D, 0);
                if (tick == 24) summon(target);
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
        if (move != PHASE) rest = Math.max(4, 18 - stage * 6);
        // en la fase final encadena zarpazos
        if (stage >= 2 && (move == POUNCE || move == DASH) && rand.nextBoolean()) rest = 2;
        move = 0;
        stopAnimation();
    }

    private void pounce(EntityLivingBase target) {
        if (tick < 12) {
            face(target);
            if (target != null) {
                aimX = target.posX;
                aimZ = target.posZ;
            }
        } else if (tick == 12) {
            double dx = aimX - posX, dz = aimZ - posZ;
            motionX = dx * 0.11D;
            motionZ = dz * 0.11D;
            motionY = 0.65D;
            velocityChanged = true;
        } else if (!landed && tick > 16 && (onGround || tick >= length - 8)) {
            landed = true;
            impact(3.0D, 1.2F, 0.6D);
        }
    }

    private void dash(EntityLivingBase target) {
        if (tick < 15) {
            face(target);
            if (target != null) {
                double[] dir = towards(target.posX, target.posZ);
                aimX = dir[0];
                aimZ = dir[1];
            }
        } else if (tick < 32) {
            // la direccion queda fija: se puede esquivar
            turn(aimX, aimZ);
            motionX = aimX * 0.75D;
            motionZ = aimZ * 0.75D;
            particles("explode", posX, posY + 0.2D, posZ, 2, 0.6D, 0);
            if (!struck) {
                List<?> hit = worldObj.getEntitiesWithinAABB(EntityPlayer.class, boundingBox.expand(0.6, 0.3, 0.6));
                for (Object o : hit) {
                    struck = true;
                    damage((EntityPlayer) o, 1.3F, 1.0D);
                }
            }
        } else {
            motionX *= 0.5D;
            motionZ *= 0.5D;
        }
    }

    private void howl() {
        sound("floppamod:big.roar", 1.0F);
        ring("note", 6.0D);
        ring("explode", 4.0D);
        for (Object o : worldObj.getEntitiesWithinAABB(EntityPlayer.class, boundingBox.expand(8, 4, 8))) {
            EntityPlayer p = (EntityPlayer) o;
            if (p.capabilities.disableDamage) continue;
            p.addPotionEffect(new PotionEffect(Potion.moveSlowdown.id, 80, 1));
            p.addPotionEffect(new PotionEffect(Potion.weakness.id, 80, 0));
        }
    }

    private void slam() {
        if (tick < 12) {
            if (tick % 3 == 0) ring("smoke", 4.5D); // avisa el radio del golpe
        } else if (tick == 12) {
            motionY = 0.85D;
            velocityChanged = true;
        } else if (!landed && tick > 16 && (onGround || tick >= length - 8)) {
            landed = true;
            impact(5.0D, 1.4F, 0.9D);
            ring("largeexplode", 3.0D);
        }
    }

    /** Zarpazo: solo alcanza a quien esta delante y cerca. */
    private void claw(float factor) {
        swingItem();
        double fx = -MathHelper.sin(rotationYaw * (float) Math.PI / 180F);
        double fz = MathHelper.cos(rotationYaw * (float) Math.PI / 180F);
        for (Object o : worldObj.getEntitiesWithinAABB(EntityPlayer.class, boundingBox.expand(2.2, 0.5, 2.2))) {
            EntityPlayer p = (EntityPlayer) o;
            double[] dir = towards(p.posX, p.posZ);
            if (dir[0] * fx + dir[1] * fz > 0.25D) damage(p, factor, 0.4D);
        }
        particles("crit", posX + fx * 1.8D, posY + 1.0D, posZ + fz * 1.8D, 10, 0.5D, 0.1D);
    }

    private void impact(double radius, float factor, double push) {
        sound("random.explode", 1.4F);
        ring("explode", radius);
        for (Object o : worldObj.getEntitiesWithinAABB(EntityPlayer.class, boundingBox.expand(radius, 1, radius))) {
            EntityPlayer p = (EntityPlayer) o;
            if (getDistanceToEntity(p) <= radius) damage(p, factor, push);
        }
    }

    private void damage(EntityPlayer p, float factor, double push) {
        strike(p, (float) getEntityAttribute(SharedMonsterAttributes.attackDamage).getAttributeValue() * factor, push);
    }

    private int soldiersAlive() {
        int count = 0;
        for (Object o : worldObj.getEntitiesWithinAABB(EntityFloppaMinecraft.class, boundingBox.expand(24, 8, 24))) {
            EntityFloppaMinecraft mob = (EntityFloppaMinecraft) o;
            if (mob.isSummoned() && !mob.isGuardian() && mob.isEntityAlive()) count++;
        }
        return count;
    }

    private void summon(EntityLivingBase target) {
        for (int i = soldiersAlive(); i < 3; i++) {
            EntityFloppaMinecraft mob = new EntityFloppaMinecraft(worldObj);
            // busca un hueco libre alrededor
            for (int attempt = 0; attempt < 8; attempt++) {
                double angle = rand.nextDouble() * Math.PI * 2;
                mob.setLocationAndAngles(posX + Math.cos(angle) * 3, posY, posZ + Math.sin(angle) * 3, 0, 0);
                if (worldObj.getCollidingBoundingBoxes(mob, mob.boundingBox).isEmpty()) {
                    mob.equip(false);
                    mob.setSummoned(1200);
                    if (target != null) mob.setAttackTarget(target);
                    worldObj.spawnEntityInWorld(mob);
                    particles("explode", mob.posX, mob.posY + 1, mob.posZ, 8, 0.3D, 0);
                    break;
                }
            }
        }
    }

    // ---- curacion ----

    private boolean wantsToHeal() {
        if (stage >= 2 || heals >= MAX_HEALS || healCooldown > 0) return false;
        if (getHealth() > getMaxHealth() * 0.55F) return false;
        return findPlatform();
    }

    /** Busca los bloques de oro del templo. */
    private boolean findPlatform() {
        if (platform != null && worldObj.getBlock(platform[0], platform[1], platform[2]) == Blocks.gold_block) {
            return true;
        }
        platform = null;
        if (searchDelay > 0) {
            searchDelay--;
            return false;
        }
        searchDelay = 60;
        int bx = MathHelper.floor_double(posX), by = MathHelper.floor_double(boundingBox.minY),
                bz = MathHelper.floor_double(posZ);
        double best = Double.MAX_VALUE;
        for (int x = -20; x <= 20; x++) {
            for (int z = -20; z <= 20; z++) {
                for (int y = -3; y <= 1; y++) {
                    double d = x * x + z * z + y * y;
                    if (d < best && worldObj.getBlock(bx + x, by + y, bz + z) == Blocks.gold_block) {
                        best = d;
                        platform = new int[] { bx + x, by + y, bz + z };
                    }
                }
            }
        }
        return platform != null;
    }

    private void walkToPlatform() {
        retreat--;
        if (!findPlatform()) {
            retreat = 0;
            return;
        }
        double x = platform[0] + 0.5D, y = platform[1] + 1, z = platform[2] + 0.5D;
        if (getDistanceSq(x, y, z) < 4.0D) {
            retreat = 0;
            healed = 0;
            heals++;
            healCooldown = 600;
            start(HEAL, HEAL_TICKS);
            summonGuardian(getAttackTarget());
        } else {
            if (ticksExisted % 5 == 0) getNavigator().tryMoveToXYZ(x, y, z, 1.4D);
            if (retreat == 0) healCooldown = 200; // no pudo llegar
        }
    }

    private void healTick() {
        motionX = 0;
        motionZ = 0;
        if (worldObj.getClosestPlayerToEntity(this, 32) == null) {
            tick = length; // ya no hay combate
            return;
        }
        // la animacion dura menos que la curacion: se repite
        if (tick % 90 == 0) animate(HEAL);
        if (tick > 15) {
            float amount = Math.min(HEAL_PER_USE - healed, HEAL_PER_USE / (HEAL_TICKS - 20F));
            heal(amount);
            healed += amount;
        }
        if (tick % 3 == 0) {
            particles("happyVillager", posX, posY + 1.2D, posZ, 6, 1.0D, 0);
            particles("portal", posX, posY + 1.5D, posZ, 12, 1.0D, 0.2D);
        }
    }

    @Override
    public boolean attackEntityFrom(DamageSource source, float amount) {
        boolean hurt = super.attackEntityFrom(source, amount);
        // un golpe del jugador interrumpe la curacion
        if (hurt && !worldObj.isRemote && move == HEAL && !guardianAlive()
                && source.getEntity() instanceof EntityPlayer) {
            move = 0;
            rest = 20;
            stopAnimation();
            sound("floppamod:big.hurt", 1.3F);
            particles("angryVillager", posX, posY + 2.5D, posZ, 8, 0.8D, 0);
        }
        return hurt;
    }

    // ---- muerte ----

    /** La espada se entrega al terminar la animacion de derrota. */
    @Override
    protected void onDeathUpdate() {
        deathTime++;
        if (worldObj.isRemote) return;
        removeGuardian();
        if (deathTime % 8 == 0) particles("largeexplode", posX, posY + 1, posZ, 2, 1.0D, 0);
        if (deathTime >= DEATH_TICKS) {
            dropItem(FloppaMod.sword, 1);
            int xp = experienceValue;
            while (xp > 0) {
                int part = EntityXPOrb.getXPSplit(xp);
                xp -= part;
                worldObj.spawnEntityInWorld(new EntityXPOrb(worldObj, posX, posY, posZ, part));
            }
            for (Object o : worldObj.getEntitiesWithinAABB(EntityFloppaMinecraft.class,
                    boundingBox.expand(32, 8, 32))) {
                EntityFloppaMinecraft mob = (EntityFloppaMinecraft) o;
                if (mob.isSummoned()) mob.setDead();
            }
            particles("hugeexplosion", posX, posY + 1, posZ, 1, 0, 0);
            setDead();
        }
    }

    @Override
    protected void dropFewItems(boolean hitByPlayer, int looting) {}

    @Override
    public void writeEntityToNBT(NBTTagCompound tag) {
        super.writeEntityToNBT(tag);
        tag.setInteger("stage", stage);
        tag.setInteger("heals", heals);
    }

    @Override
    public void readEntityFromNBT(NBTTagCompound tag) {
        super.readEntityFromNBT(tag);
        stage = tag.getInteger("stage");
        heals = tag.getInteger("heals");
    }
}
