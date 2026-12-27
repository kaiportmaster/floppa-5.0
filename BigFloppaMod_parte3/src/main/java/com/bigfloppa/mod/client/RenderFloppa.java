package com.bigfloppa.mod.client;

import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.entity.Render;
import net.minecraft.client.renderer.entity.RenderManager;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.boss.BossStatus;
import net.minecraft.item.ItemBow;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ResourceLocation;

import org.lwjgl.opengl.GL11;

import com.bigfloppa.mod.entity.*;

public class RenderFloppa extends Render {

    private final Mesh big = new Mesh("big_floppa");
    private final Mesh soldier = new Mesh("floppa_minecraft");
    private final Mesh cube = new Mesh("floppa_cube");
    private final Mesh muffin = new Mesh("muffin_cat");

    /** Giro actual del brazo derecho, para que el arma lo siga. */
    private float armAngle;
    private float swingTime;

    private static ResourceLocation texture(String name) {
        return new ResourceLocation("floppamod", "textures/entity/" + name + ".png");
    }

    @Override
    public void doRender(Entity e, double x, double y, double z, float yaw, float pt) {
        swingTime = e.ticksExisted + pt;
        EntityLivingBase living = e instanceof EntityLivingBase ? (EntityLivingBase) e : null;
        float swing = 0, amount = 0;
        if (living != null) {
            yaw = living.prevRenderYawOffset + wrap(living.renderYawOffset - living.prevRenderYawOffset) * pt;
            amount = Math.min(1, living.prevLimbSwingAmount + (living.limbSwingAmount - living.prevLimbSwingAmount) * pt);
            swing = living.limbSwing - living.limbSwingAmount * (1 - pt);
        }
        if (e instanceof EntityBrain && ((EntityBrain) e).isBoss()) {
            BossStatus.setBossStatus((EntityBrain) e, false);
        }

        GL11.glPushMatrix();
        GL11.glTranslated(x, y, z);
        GL11.glRotatef(180 - yaw, 0, 1, 0);
        GL11.glDisable(GL11.GL_CULL_FACE);
        GL11.glEnable(GL11.GL_ALPHA_TEST);
        boolean hurt = living != null && (living.hurtTime > 0 || living.deathTime > 0);
        if (hurt) GL11.glColor3f(1.0F, 0.5F, 0.5F);
        else GL11.glColor3f(1.0F, 1.0F, 1.0F);

        if (e instanceof EntityFloppaMinecraft) {
            drawAnimated(soldier, "floppa_minecraft", swing, amount, living.getSwingProgress(pt), 0, 0);
            drawHeld((EntityLivingBase) e);
        } else if (e instanceof EntityBigFloppa) {
            GL11.glScalef(2.0F, 2.0F, 2.0F);
            EntityBigFloppa b = (EntityBigFloppa) e;
            poseBig(b, amount, pt);
            drawAnimated(big, "big_floppa", swing, amount, 0, b.action(), b.actionProgress(pt));
        } else if (e instanceof EntityGuardian) {
            GL11.glScalef(0.5F, 0.5F, 0.5F);
            drawAnimated(big, "big_floppa", e.ticksExisted * 0.6F, 0.8F, 0, 0, 0);
        } else if (e instanceof EntityFloppaProjectile) {
            GL11.glRotatef((e.ticksExisted + pt) * 30, 1, 0, 0);
            GL11.glTranslatef(0, -0.25F, 0);
            GL11.glScalef(0.5F, 0.5F, 0.5F);
            drawCube(cube, "floppa_cube", 1);
        } else if (e instanceof EntityMiniMuffin) {
            GL11.glScalef(0.6F, 0.6F, 0.6F);
            drawCube(muffin, "muffin_cat", 1);
        } else if (e instanceof EntityHealCake) {
            drawCakeWalls(4);
            GL11.glTranslatef(0, 0.3F, 0);
            drawCakeWalls(4);
        } else if (e instanceof EntityCubeCopy) {
            GL11.glScalef(0.7F, 0.7F, 0.7F);
            drawCube(cube, "floppa_cube", 1);
        } else if (e instanceof EntityFloppaCube) {
            EntityFloppaCube c = (EntityFloppaCube) e;
            float s = c.scale();
            if (c.transformTicks() > 0) {
                float t = (c.transformTicks() - pt) / 60F;
                GL11.glRotatef(t * 1440, 0, 1, 0);
                s += (2.0F - s) * t;
            }
            float squash = c.isSitting() ? 0.85F : 1 + (float) Math.max(-0.2, Math.min(0.25, c.motionY * 0.5));
            GL11.glScalef(s / squash, s * squash, s / squash);
            poseBlob(c, swing, amount, pt);
            drawCube(cube, "floppa_cube", earTwitch(c, pt));
            if (c.hasArmor()) {
                bindTexture(texture("cube_armor"));
                GL11.glTranslatef(0, -0.02F, 0);
                GL11.glScalef(1.05F, 1.05F, 1.05F);
                cube.parts.get(0).draw();
            }
        } else if (e instanceof EntityMuffinCat) {
            EntityMuffinCat m = (EntityMuffinCat) e;
            float s = m.isSummon() ? 0.7F : 1.8F;
            if (m.deathTime > 0) GL11.glRotatef(Math.min(90, (m.deathTime + pt) * 3.5F), 0, 0, 1);
            GL11.glScalef(s, s, s);
            poseBlob(m, swing, amount, pt);
            drawCube(muffin, "muffin_cat", earTwitch(m, pt));
            drawCakeWalls(m.isSummon() ? 4 : m.stage() == 0 ? 4 : m.stage() == 1 ? 3 : 1);
        }

        GL11.glColor3f(1.0F, 1.0F, 1.0F);
        GL11.glEnable(GL11.GL_CULL_FACE);
        GL11.glPopMatrix();
    }

    private static float wrap(float angle) {
        while (angle < -180) angle += 360;
        while (angle >= 180) angle -= 360;
        return angle;
    }

    /** Muffin Cat y Floppa Cube: saltitos, respiracion, zarpazo, salto, disparo y golpe contra el suelo. */
    private void poseBlob(EntityBrain e, float swing, float amount, float pt) {
        float step = (float) Math.sin(swing * 0.66F) * amount;
        float breath = (float) Math.sin((e.ticksExisted + pt) * 0.1F) * 0.025F;
        float p = e.actionProgress(pt);
        float wave = (float) Math.sin(p * Math.PI);
        float lean = 0, stretch = 1 + breath;
        int action = e.action();
        if (action == EntityBrain.CLAW) {
            lean = -28 * wave;
            GL11.glTranslatef(0, 0, -0.3F * wave);
        } else if (action == EntityBrain.JUMP) {
            stretch += p < 0.2F ? -p : 0.25F * wave;
        } else if (action == EntityBrain.SHOOT) {
            lean = p < 0.4F ? p * 60 : (1 - p) * 70 - 18 * wave;
        } else if (action == EntityBrain.HOP) {
            stretch += p < 0.3F ? -p : 0.25F * (float) Math.sin((p - 0.3F) / 0.7F * Math.PI);
        } else if (action == EntityBrain.ORB) {
            lean = p < 0.6F ? p * 35 : -25 * (1 - p) / 0.4F;
        } else if (action == EntityBrain.BOUNCES) {
            lean = 10 * (float) Math.sin(p * Math.PI * 10);
        } else if (action == EntityBrain.BLINK) {
            stretch *= Math.max(0.05F, Math.abs(p - 0.5F) * 2);
        } else if (action == EntityBrain.WAVE) {
            stretch += p < 0.55F ? -0.5F * p : 0.5F * (1 - p);
        } else if (action == EntityBrain.DIVIDE || action == EntityBrain.PHASE) {
            GL11.glRotatef((float) Math.sin(p * Math.PI * 12) * 12, 0, 1, 0);
            stretch += 0.15F * (float) Math.sin(p * Math.PI * 6);
        } else if (action == EntityBrain.HEAL) {
            stretch += 0.1F * (float) Math.sin((e.ticksExisted + pt) * 0.4F);
        } else if (action == EntityBrain.BITE) {
            lean = -35 * wave;
            GL11.glTranslatef(0, 0, -0.45F * wave);
        } else if (action == EntityBrain.RAIN) {
            lean = 20 * wave;
            stretch += 0.12F * (float) Math.sin(p * Math.PI * 6);
        } else if (action == EntityBrain.ROLL) {
            if (p < 0.33F) stretch -= p * 0.7F; // se agacha antes de rodar
            else if (p < 0.73F) {
                GL11.glTranslatef(0, 0.45F, 0);
                GL11.glRotatef(-(p - 0.33F) / 0.4F * 1440, 1, 0, 0);
                GL11.glTranslatef(0, -0.45F, 0);
            }
        } else if (action == EntityBrain.CREAM) {
            stretch += p < 0.6F ? -0.45F * p : 0.4F * (1 - p);
        } else if (action == EntityBrain.TRAP) {
            lean = p < 0.5F ? p * 45 : -30 * (1 - p);
        } else if (action == EntityBrain.EAT) {
            lean = -22 - 10 * (float) Math.abs(Math.sin((e.ticksExisted + pt) * 0.5F));
        } else if (action == EntityBrain.BOUNCE) {
            stretch -= 0.3F * (1 - p) * (float) Math.abs(Math.cos(p * Math.PI * 3));
        }
        GL11.glTranslatef(0, Math.abs(step) * 0.12F, 0);
        GL11.glRotatef(step * 9, 0, 0, 1);
        if (e.hurtTime > 0) lean += e.hurtTime * 1.2F;
        GL11.glRotatef(lean, 1, 0, 0);
        float wide = 1 / (float) Math.sqrt(stretch);
        GL11.glScalef(wide, stretch, wide);
    }

    private static float earTwitch(EntityBrain e, float pt) {
        float t = (e.ticksExisted + e.getEntityId() * 7) % 70 + pt;
        return t < 8 ? 1 - 0.25F * (float) Math.abs(Math.sin(t * Math.PI / 4)) : 1;
    }

    /** Cuerpo entero de Big Floppa: reposo, carrera, ataques, curacion, dano y muerte. */
    private void poseBig(EntityBigFloppa b, float amount, float pt) {
        int action = b.action();
        float p = b.actionProgress(pt);
        float time = b.ticksExisted + pt;
        float tilt = 0, lift = (float) Math.sin(time * 0.08F) * 0.01F, crouch = 0, roll = 0;
        if (action == 0 && amount > 0.6F) {
            // carrera: el cuerpo sube, baja y cabecea
            lift += (float) Math.abs(Math.sin(time * 0.6F)) * 0.08F;
            tilt = (float) Math.sin(time * 0.6F) * 5;
        } else if (action == EntityBrain.SWIPE || action == EntityBrain.DOUBLE) {
            crouch = 0.12F * (float) Math.sin(p * Math.PI);
        } else if (action == EntityBrain.POUNCE) {
            if (p < 0.3F) crouch = p;
            else tilt = 25 * (float) Math.sin((p - 0.3F) / 0.7F * Math.PI * 2);
        } else if (action == EntityBrain.DASH) {
            if (p < 0.33F) {
                crouch = p * 0.8F;
                roll = (float) Math.sin(time * 1.5F) * 3;
            } else if (p < 0.72F) tilt = -10;
        } else if (action == EntityBrain.HOWL) {
            tilt = 28 * Math.min(1, (float) Math.sin(p * Math.PI) * 1.8F);
        } else if (action == EntityBrain.SLAM) {
            if (p < 0.3F) crouch = p;
            else tilt = 40 * (float) Math.sin(Math.min(1, (p - 0.3F) * 2.5F) * Math.PI);
        } else if (action == EntityBrain.SUMMON || action == EntityBrain.PHASE) {
            roll = (float) Math.sin(time * 1.2F) * 4;
            tilt = 12 * (float) Math.sin(p * Math.PI);
        } else if (action == EntityBrain.HEAL) {
            crouch = 0.2F;
            lift += (float) Math.sin(time * 0.3F) * 0.015F;
        }
        if (b.hurtTime > 0) tilt += b.hurtTime * 0.8F;
        if (b.deathTime > 0) roll = Math.min(90, (b.deathTime + pt) * 3.5F);
        GL11.glTranslatef(0, lift, 0);
        GL11.glRotatef(roll, 0, 0, 1);
        GL11.glScalef(1 + crouch * 0.3F, 1 - crouch, 1 + crouch * 0.3F);
        GL11.glTranslatef(0, 0, 0.33F);
        GL11.glRotatef(tilt, 1, 0, 0);
        GL11.glTranslatef(0, 0, -0.33F);
    }

    private void drawCube(Mesh mesh, String name, float ears) {
        bindTexture(texture(name));
        mesh.parts.get(0).draw();
        bindTexture(texture(name + "_ears"));
        GL11.glPushMatrix();
        GL11.glTranslatef(0, 0.9F, 0);
        GL11.glScalef(1, ears, 1);
        GL11.glTranslatef(0, -0.9F, 0);
        mesh.parts.get(1).draw();
        GL11.glPopMatrix();
    }

    private void drawAnimated(Mesh mesh, String name, float swing, float amount, float attack, int action,
            float p) {
        bindTexture(texture(name));
        for (Mesh.Part part : mesh.parts) {
            String n = part.name.toLowerCase();
            float angle = 0;
            float walk = (float) Math.cos(swing * 0.66F) * amount * 40;
            if (n.contains("leg")) {
                boolean opposite = n.contains("right") ^ n.contains("back");
                angle = opposite ? -walk : walk;
            } else if (n.contains("arm")) {
                angle = n.contains("right") ? walk + (float) Math.sin(attack * Math.PI) * 80 : -walk;
            } else if (n.contains("tail")) {
                angle = (float) Math.sin(swing * 0.5F) * 10;
            }
            float wave = (float) Math.sin(p * Math.PI);
            if (action == EntityBrain.CLAW && n.equals("front_right_leg")) angle = 95 * wave;
            if (action == EntityBrain.SWIPE && n.equals("front_right_leg")) angle = swipe(p, 0F, 1F);
            if (action == EntityBrain.DOUBLE && n.equals("front_right_leg")) angle = swipe(p, 0F, 0.57F);
            if (action == EntityBrain.DOUBLE && n.equals("front_left_leg")) angle = swipe(p, 0.36F, 0.93F);
            if (action == EntityBrain.SLAM && n.startsWith("front_")) angle = 70 * wave;
            if (n.equals("rightarm")) armAngle = angle;
            boolean headPart = n.equals("head") || n.endsWith("_ear");
            GL11.glPushMatrix();
            // cabeza y orejas se mueven juntas, alrededor del cuello
            if (headPart && action == EntityBrain.HOWL) rotateAround(0, 0.76F, -0.5F, 30 * wave);
            if (headPart && action == EntityBrain.DASH) rotateAround(0, 0.76F, -0.5F, -25 * wave);
            if (headPart && action == EntityBrain.HEAL) rotateAround(0, 0.76F, -0.5F, -20);
            if (headPart && action == 0 && mesh == big) {
                // en reposo mira de vez en cuando hacia los lados
                float look = (float) Math.sin(swingTime * 0.04F);
                GL11.glTranslatef(0, 0.76F, -0.5F);
                GL11.glRotatef(look * look * look * 25, 0, 1, 0);
                GL11.glTranslatef(0, -0.76F, 0.5F);
            }
            if (headPart && action == EntityBrain.ROAR) rotateAround(0, 0.76F, -0.5F, 25 * wave);
            if (headPart && action == EntityBrain.CHARGE) rotateAround(0, 0.76F, -0.5F, -30 * wave);
            rotateAround(part.px, part.py, part.pz, angle);
            part.draw();
            GL11.glPopMatrix();
        }
    }

    /** Zarpazo entre dos momentos de la animacion: levanta la pata y la baja de golpe. */
    private static float swipe(float p, float from, float to) {
        float t = (p - from) / (to - from);
        if (t <= 0 || t >= 1) return 0;
        return t < 0.45F ? 110 * t / 0.45F : 110 * (1 - (t - 0.45F) / 0.55F) - 30 * (float) Math.sin((t - 0.45F) / 0.55F * Math.PI);
    }

    private static void rotateAround(float x, float y, float z, float angle) {
        GL11.glTranslatef(x, y, z);
        GL11.glRotatef(angle, 1, 0, 0);
        GL11.glTranslatef(-x, -y, -z);
    }

    /** Pone la empunadura en la mano derecha; la espada apunta al frente y el arco queda vertical. */
    private void drawHeld(EntityLivingBase e) {
        ItemStack stack = e.getHeldItem();
        if (stack == null) return;
        for (Mesh.Part part : soldier.parts) {
            if (part.name.equalsIgnoreCase("RightArm")) {
                GL11.glPushMatrix();
                rotateAround(part.px, part.py, part.pz, armAngle);
                GL11.glTranslatef(0.34F, 0.90F, -0.07F);
                boolean bow = stack.getItem() instanceof ItemBow;
                if (bow) GL11.glRotatef(44.537F, -0.4306F, 0.8888F, -0.1567F);
                else GL11.glRotatef(83.763F, -0.8588F, 0.4059F, -0.3126F);
                GL11.glScalef(0.65F, 0.65F, 0.65F);
                if (bow) GL11.glTranslatef(0.0207F, -0.6954F, 0.0454F);
                else GL11.glTranslatef(0.0986F, 0.0259F, -0.0475F);
                RenderManager.instance.itemRenderer.renderItem(e, stack, 0);
                GL11.glPopMatrix();
            }
        }
    }

    /** El pastel que rodea al Muffin Cat; se rompe al perder vida. */
    private void drawCakeWalls(int walls) {
        bindTexture(texture("cake_wall"));
        for (int i = 0; i < walls; i++) {
            GL11.glPushMatrix();
            GL11.glRotatef(i * 90, 0, 1, 0);
            Tessellator t = Tessellator.instance;
            t.startDrawingQuads();
            t.setNormal(0, 0, -1);
            t.addVertexWithUV(-0.58, 0, -0.58, 0, 1);
            t.addVertexWithUV(0.58, 0, -0.58, 1, 1);
            t.addVertexWithUV(0.58, 0.35, -0.58, 1, 0);
            t.addVertexWithUV(-0.58, 0.35, -0.58, 0, 0);
            t.draw();
            GL11.glPopMatrix();
        }
    }

    @Override
    protected ResourceLocation getEntityTexture(Entity entity) {
        return texture("big_floppa");
    }
}
