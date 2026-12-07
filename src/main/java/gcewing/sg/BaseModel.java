// ------------------------------------------------------------------------------------------------
//
// Greg's Mod Base for 1.8 - Model
//
// ------------------------------------------------------------------------------------------------

package gcewing.sg;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.List;

import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.ResourceLocation;

import org.joml.Vector3d;

import com.google.gson.Gson;

import gcewing.sg.interfaces.IModel;
import gcewing.sg.interfaces.IRenderTarget;
import gcewing.sg.interfaces.ITexture;
import gcewing.sg.utils.Face;
import gcewing.sg.utils.Trans3;

public class BaseModel implements IModel {

    private static final Gson gson = new Gson();

    private static final int[] QUAD_PERIMETER = { 0, 3, 1, 2 };
    private static final int[] QUAD_TRIANGLE_FIRST = { 0, 1, 2 };
    private static final int[] QUAD_TRIANGLE_SECOND = { 1, 0, 3 };

    private transient boolean useQuads;

    public double[] bounds;
    public Face[] faces;
    public double[][] boxes;

    public static BaseModel fromResource(ResourceLocation location) {
        String path = String.format("/assets/%s/%s", location.getResourceDomain(), location.getResourcePath());
        try (InputStream stream = BaseModel.class.getResourceAsStream(path)) {
            if (stream == null) throw new IllegalStateException("Cannot find model " + path);
            BaseModel model = gson.fromJson(new InputStreamReader(stream, StandardCharsets.UTF_8), BaseModel.class);
            model.prepare();
            return model;
        } catch (IOException e) {
            throw new IllegalStateException("Cannot read model " + path, e);
        }
    }

    private static boolean isQuad(Face face) {
        if (face.vertices.length != 4 || face.triangles.length != 2
                || !Arrays.equals(face.triangles[0], QUAD_TRIANGLE_FIRST)
                || !Arrays.equals(face.triangles[1], QUAD_TRIANGLE_SECOND))
            return false;

        // Both diagonals must share a midpoint in model space and UV space.
        double[][] corners = face.vertices;
        for (int i = 0; i < 8; i++) {
            if (i >= 3 && i <= 5) {
                for (int j = 1; j < 4; j++) {
                    if (corners[j][i] != corners[0][i]) return false;
                }
            } else if (Math.abs(corners[0][i] + corners[1][i] - corners[2][i] - corners[3][i]) > 1e-8) {
                return false;
            }
        }
        return face.normal.lengthSquared() > 0;
    }

    public static void emitFace(Face face, int[] corners, Trans3 transform, IRenderTarget renderer, Vector3d position,
            Vector3d normal) {
        for (int index : corners) {
            double[] v = face.vertices[index];
            transform.p(v[0], v[1], v[2], position);
            transform.v(v[3], v[4], v[5], normal);
            renderer.setNormal(normal);
            renderer.addVertex(position, v[6], v[7]);
        }
        renderer.endFace();
    }

    public AxisAlignedBB getBounds() {
        return AxisAlignedBB.getBoundingBox(bounds[0], bounds[1], bounds[2], bounds[3], bounds[4], bounds[5]);
    }

    public void prepare() {
        useQuads = true;
        for (Face face : faces) {
            double[][] p = face.vertices;
            int[] t = face.triangles[0];
            Vector3d vector0 = new Vector3d(p[t[0]][0], p[t[0]][1], p[t[0]][2]);
            Vector3d vector1 = new Vector3d(p[t[1]][0], p[t[1]][1], p[t[1]][2]);
            Vector3d vector2 = new Vector3d(p[t[2]][0], p[t[2]][1], p[t[2]][2]);
            face.normal = vector1.sub(vector0).normalize().cross(vector2.sub(vector0));
            useQuads = useQuads && isQuad(face);
        }
    }

    public void addBoxesToList(Trans3 t, List list) {
        if (boxes != null && boxes.length > 0) {
            for (double[] box : boxes) {
                addBoxToList(box, t, list);
            }
        } else {
            addBoxToList(bounds, t, list);
        }
    }

    public void addBoxToList(double[] b, Trans3 t, List list) {
        t.addBox(b[0], b[1], b[2], b[3], b[4], b[5], list);
    }

    public void render(Trans3 t, IRenderTarget renderer, ITexture... textures) {
        Vector3d position = new Vector3d();
        Vector3d normal = new Vector3d();
        for (Face face : faces) {
            ITexture texture = textures[Math.min(face.texture, textures.length - 1)];
            if (texture == null) continue;
            renderer.setTexture(texture);
            if (useQuads && renderer.tryBeginQuad()) {
                // Opposite corners 0 and 1 retain the original triangulation diagonal.
                emitFace(face, QUAD_PERIMETER, t, renderer, position, normal);
            } else {
                for (int[] triangle : face.triangles) {
                    renderer.beginTriangle();
                    emitFace(face, triangle, t, renderer, position, normal);
                }
            }
        }
    }

}
