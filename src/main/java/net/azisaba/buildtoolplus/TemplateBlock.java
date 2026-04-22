package net.azisaba.buildtoolplus;

public class TemplateBlock {
    private final int offsetX;
    private final int offsetY;
    private final int offsetZ;
    private final String blockData;

    public TemplateBlock(int offsetX, int offsetY, int offsetZ, String blockData) {
        this.offsetX = offsetX;
        this.offsetY = offsetY;
        this.offsetZ = offsetZ;
        this.blockData = blockData;
    }

    public int getOffsetX() {
        return offsetX;
    }

    public int getOffsetY() {
        return offsetY;
    }

    public int getOffsetZ() {
        return offsetZ;
    }

    public String getBlockData() {
        return blockData;
    }
}

