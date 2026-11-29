import com.badlogic.gdx.graphics.VertexAttributes;

/** Inspect the two installed terrain meshes during the mesh-order integration replay. */
final class BoundaryReplay {
    static void verify(TripDesktop game, boolean westSolid, boolean eastSolid) {
        var west = game.world.resources.get(0);
        var east = game.world.resources.get(1);
        TripReplay.check(west.x() + 1 == east.x() && west.y() == east.y() && west.z() == east.z(),
                "Expected adjacent resource cells");
        var terrain = game.terrain;
        var westColumn = terrain.column(west.x(), west.z());
        var eastColumn = terrain.column(east.x(), east.z());
        TripReplay.check(!westColumn.equals(eastColumn), "Expected distinct boundary columns");
        verifySide(game, west, westColumn, east.x(), westSolid, westSolid && !eastSolid ? 1 : 0);
        verifySide(game, east, eastColumn, east.x(), eastSolid, eastSolid && !westSolid ? -1 : 0);
    }

    private static void verifySide(TripDesktop game, TripWorld.Cell cell, TripTerrain.Column column,
                                   int planeX, boolean solid, int expectedNormal) {
        boolean collision = game.world.blocked(cell.x() + 0.5, cell.y(), cell.z() + 0.5);
        TripReplay.check(collision == solid, "Wrong collision at " + cell);
        var model = game.terrain.loaded.get(column);
        TripReplay.check(model != null, "Missing boundary column " + column);
        int faceTriangles = 0;
        for (var part : model.model.meshParts) {
            var mesh = part.mesh;
            int stride = mesh.getVertexSize() / Float.BYTES;
            int position = mesh.getVertexAttribute(VertexAttributes.Usage.Position).offset / Float.BYTES;
            float[] vertices = new float[mesh.getNumVertices() * stride];
            short[] indices = new short[part.size];
            mesh.getVertices(vertices);
            mesh.getIndices(part.offset, part.size, indices, 0);
            for (int i = 0; i < indices.length; i += 3) {
                int a = Short.toUnsignedInt(indices[i]) * stride + position;
                int b = Short.toUnsignedInt(indices[i + 1]) * stride + position;
                int c = Short.toUnsignedInt(indices[i + 2]) * stride + position;
                if (vertices[a] != planeX || vertices[b] != planeX || vertices[c] != planeX) continue;
                float ay = vertices[a + 1], by = vertices[b + 1], cy = vertices[c + 1];
                float az = vertices[a + 2], bz = vertices[b + 2], cz = vertices[c + 2];
                if (Math.floor((ay + by + cy) / 3) != cell.y()
                        || Math.floor((az + bz + cz) / 3) != cell.z()) continue;
                float normal = (by - ay) * (cz - az) - (bz - az) * (cy - ay);
                TripReplay.check(normal == expectedNormal, "Unexpected boundary triangle at " + cell);
                faceTriangles++;
            }
        }
        TripReplay.check(faceTriangles == (expectedNormal == 0 ? 0 : 2), "Wrong face count at " + cell);
    }

    static void reload(TripDesktop game) {
        var world = game.world;
        double originalX = world.x;
        world.x = world.maxX - 0.5;
        game.terrain.stream();
        for (var cell : world.resources)
            TripReplay.check(!game.terrain.loaded.containsKey(game.terrain.column(cell.x(), cell.z())),
                    "Boundary column stayed loaded");
        world.x = originalX;
        game.terrain.stream();
    }
}
