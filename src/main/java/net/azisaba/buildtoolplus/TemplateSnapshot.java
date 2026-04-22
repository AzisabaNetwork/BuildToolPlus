package net.azisaba.buildtoolplus;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.UUID;

public class TemplateSnapshot {
    private final String name;
    private final UUID creator;
    private final long createdAt;
    private final int sizeX;
    private final int sizeY;
    private final int sizeZ;
    private final List<TemplateBlock> blocks;

    public TemplateSnapshot(String name, UUID creator, long createdAt, int sizeX, int sizeY, int sizeZ, List<TemplateBlock> blocks) {
        this.name = name;
        this.creator = creator;
        this.createdAt = createdAt;
        this.sizeX = sizeX;
        this.sizeY = sizeY;
        this.sizeZ = sizeZ;
        this.blocks = Collections.unmodifiableList(new ArrayList<>(blocks));
    }

    public String getName() {
        return name;
    }

    public UUID getCreator() {
        return creator;
    }

    public long getCreatedAt() {
        return createdAt;
    }

    public int getSizeX() {
        return sizeX;
    }

    public int getSizeY() {
        return sizeY;
    }

    public int getSizeZ() {
        return sizeZ;
    }

    public List<TemplateBlock> getBlocks() {
        return blocks;
    }

    public int getBlockCount() {
        return blocks.size();
    }
}

