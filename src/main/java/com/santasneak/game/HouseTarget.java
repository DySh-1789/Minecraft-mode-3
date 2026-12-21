package com.santasneak.game;

import net.minecraft.util.math.BlockPos;

import java.util.UUID;

public class HouseTarget {
    private final BlockPos treePos;
    private final BlockPos bedPos;
    private final UUID ownerId;
    private boolean delivered;
    private boolean alerted;

    public HouseTarget(BlockPos treePos, BlockPos bedPos, UUID ownerId) {
        this.treePos = treePos;
        this.bedPos = bedPos;
        this.ownerId = ownerId;
    }

    public BlockPos getTreePos() {
        return treePos;
    }

    public BlockPos getBedPos() {
        return bedPos;
    }

    public UUID getOwnerId() {
        return ownerId;
    }

    public boolean isDelivered() {
        return delivered;
    }

    public void setDelivered(boolean delivered) {
        this.delivered = delivered;
    }

    public boolean isAlerted() {
        return alerted;
    }

    public void setAlerted(boolean alerted) {
        this.alerted = alerted;
    }
}
