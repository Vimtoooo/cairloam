import java.io.*;

/** A committed change to one shared cell. Zero is air. */
record SharedEdit(TripWorld.Cell cell, int kind) {
    void write(DataOutput out, boolean includeKind) throws IOException {
        out.writeInt(cell.x()); out.writeInt(cell.y()); out.writeInt(cell.z());
        if (includeKind) out.writeByte(kind);
    }

    static SharedEdit read(DataInput in, boolean includeKind) throws IOException {
        var cell = new TripWorld.Cell(in.readInt(),in.readInt(),in.readInt());
        return new SharedEdit(cell,includeKind ? in.readUnsignedByte() : 0);
    }
}
