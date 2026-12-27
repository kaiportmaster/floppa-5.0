package com.bigfloppa.mod.client;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.util.ArrayList;
import java.util.List;

import net.minecraft.client.renderer.Tessellator;

import org.lwjgl.opengl.GL11;

/** Lee los modelos convertidos desde los .gltf y .obj originales. */
public class Mesh {

    public static class Part {

        public final String name;
        public final float px, py, pz;
        final List<float[]> vertices = new ArrayList<float[]>();

        Part(String name, float px, float py, float pz) {
            this.name = name;
            this.px = px;
            this.py = py;
            this.pz = pz;
        }

        public void draw() {
            Tessellator t = Tessellator.instance;
            t.startDrawing(GL11.GL_TRIANGLES);
            for (int i = 0; i + 2 < vertices.size(); i += 3) {
                float[] a = vertices.get(i), b = vertices.get(i + 1), c = vertices.get(i + 2);
                float ux = b[0] - a[0], uy = b[1] - a[1], uz = b[2] - a[2];
                float vx = c[0] - a[0], vy = c[1] - a[1], vz = c[2] - a[2];
                float nx = uy * vz - uz * vy, ny = uz * vx - ux * vz, nz = ux * vy - uy * vx;
                float l = (float) Math.sqrt(nx * nx + ny * ny + nz * nz);
                if (l > 0) t.setNormal(nx / l, ny / l, nz / l);
                for (int k = i; k < i + 3; k++) {
                    float[] v = vertices.get(k);
                    t.addVertexWithUV(v[0], v[1], v[2], v[3], v[4]);
                }
            }
            t.draw();
        }
    }

    public final List<Part> parts = new ArrayList<Part>();

    public Mesh(String name) {
        String path = "/assets/floppamod/models/" + name + ".mesh";
        try {
            BufferedReader in = new BufferedReader(new InputStreamReader(Mesh.class.getResourceAsStream(path), "UTF-8"));
            Part part = null;
            for (String line = in.readLine(); line != null; line = in.readLine()) {
                String[] s = line.split(" ");
                if (s[0].equals("p")) {
                    part = new Part(s[1], Float.parseFloat(s[2]), Float.parseFloat(s[3]), Float.parseFloat(s[4]));
                    parts.add(part);
                } else if (s[0].equals("v")) {
                    float[] v = new float[5];
                    for (int i = 0; i < 5; i++) v[i] = Float.parseFloat(s[i + 1]);
                    part.vertices.add(v);
                }
            }
            in.close();
        } catch (Exception e) {
            throw new RuntimeException("No se pudo leer " + path, e);
        }
    }
}
