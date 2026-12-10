package io.github.lumi010.echorelay;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.properties.AttachFace;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.Vec3;

final class VaultRoom {
    static final Vec3 ENTRY = new Vec3(0.5, 72, 6.5);
    static final BlockPos BLUE_PLATE = new BlockPos(-5, 72, 0);
    static final BlockPos GOLD_PLATE = new BlockPos(5, 72, 0);
    static final BlockPos RECORD_BUTTON = new BlockPos(-2, 73, 5);
    static final BlockPos PLAY_BUTTON = new BlockPos(2, 73, 5);

    private static final int FLOOR = 71;
    private static final int CEILING = 77;
    private static final BlockPos BLUE_LAMP = BLUE_PLATE.below();
    private static final BlockPos GOLD_LAMP = GOLD_PLATE.below();
    private static final int GATE_Z = -5;
    private static final BlockPos EXIT = new BlockPos(0, 72, -9);
    private static final DustParticleOptions ECHO = new DustParticleOptions(0x58EFFF, 1.25f);
    private static final DustParticleOptions GOLD = new DustParticleOptions(0xFFC84A, 1.1f);

    private final ServerLevel level;
    private boolean blueLit;
    private boolean goldLit;

    VaultRoom(ServerLevel level) {
        this.level = level;
    }

    ServerLevel level() {
        return level;
    }

    void build() {
        for (int z = -10; z <= 8; z++) {
            for (int x = -9; x <= 9; x++) {
                boolean perimeter = Math.abs(x) == 9 || z == -10 || z == 8;
                boolean partition = z == GATE_Z && Math.abs(x) > 1;
                place(new BlockPos(x, FLOOR, z), floorAt(x, z));
                place(new BlockPos(x, CEILING, z), z % 4 == 0
                        ? Blocks.POLISHED_BLACKSTONE_BRICKS : Blocks.DEEPSLATE_TILES);
                for (int y = FLOOR + 1; y < CEILING; y++) {
                    Block fill = perimeter || partition ? Blocks.POLISHED_DEEPSLATE : Blocks.AIR;
                    place(new BlockPos(x, y, z), fill);
                }
            }
        }

        for (int z = -8; z <= 6; z += 2) {
            place(new BlockPos(-8, CEILING - 1, z), Blocks.SEA_LANTERN);
            place(new BlockPos(8, CEILING - 1, z), Blocks.OCHRE_FROGLIGHT);
        }
        for (int x = -7; x <= 7; x++) {
            place(new BlockPos(x, 75, GATE_Z), Blocks.CHISELED_POLISHED_BLACKSTONE);
        }
        for (int y = 72; y <= 74; y++) {
            place(new BlockPos(-2, y, GATE_Z + 1), y == 73 ? Blocks.SEA_LANTERN : Blocks.CYAN_CONCRETE);
            place(new BlockPos(2, y, GATE_Z + 1), y == 73 ? Blocks.OCHRE_FROGLIGHT : Blocks.YELLOW_TERRACOTTA);
        }
        for (int x = -2; x <= 2; x++) {
            place(new BlockPos(x, 75, GATE_Z + 1), Blocks.WAXED_EXPOSED_CUT_COPPER);
        }

        colorPlate(BLUE_PLATE, Blocks.CYAN_CONCRETE, Blocks.CYAN_CARPET);
        colorPlate(GOLD_PLATE, Blocks.YELLOW_CONCRETE, Blocks.YELLOW_CARPET);
        console(RECORD_BUTTON, Blocks.CYAN_CONCRETE, Blocks.WARPED_BUTTON);
        console(PLAY_BUTTON, Blocks.YELLOW_CONCRETE, Blocks.BAMBOO_BUTTON);
        place(EXIT.below(), Blocks.OCHRE_FROGLIGHT);
        reset();
    }

    private static Block floorAt(int x, int z) {
        if (z >= 1 && z <= 6 && Math.abs(x) == 5) {
            if (z == 2 || z == 5) {
                return x < 0 ? Blocks.SEA_LANTERN : Blocks.OCHRE_FROGLIGHT;
            }
            return x < 0 ? Blocks.CYAN_TERRACOTTA : Blocks.YELLOW_TERRACOTTA;
        }
        return Math.abs(x) <= 1 ? Blocks.POLISHED_BLACKSTONE : Blocks.DEEPSLATE_TILES;
    }

    private void colorPlate(BlockPos plate, Block border, Block carpet) {
        for (Direction direction : Direction.Plane.HORIZONTAL) {
            place(plate.below().relative(direction), border);
        }
        place(plate, carpet);
    }

    private void console(BlockPos button, Block base, Block control) {
        place(button.below(), base);
        level.setBlock(button, control.defaultBlockState().setValue(BlockStateProperties.ATTACH_FACE, AttachFace.FLOOR),
                Block.UPDATE_CLIENTS);
    }

    void reset() {
        blueLit = false;
        goldLit = false;
        setLamp(BLUE_LAMP, false);
        setLamp(GOLD_LAMP, false);
        for (int x = -1; x <= 1; x++) {
            for (int y = 72; y <= 74; y++) {
                place(new BlockPos(x, y, GATE_Z), Blocks.TINTED_GLASS);
            }
        }
    }

    void setSignals(boolean blue, boolean gold) {
        if (blueLit != blue) {
            blueLit = blue;
            setLamp(BLUE_LAMP, blue);
        }
        if (goldLit != gold) {
            goldLit = gold;
            setLamp(GOLD_LAMP, gold);
        }
    }

    private void setLamp(BlockPos position, boolean lit) {
        level.setBlock(position, Blocks.WAXED_COPPER_BULB.defaultBlockState()
                .setValue(BlockStateProperties.LIT, lit), Block.UPDATE_CLIENTS);
    }

    void openGate() {
        for (int x = -1; x <= 1; x++) {
            for (int y = 72; y <= 74; y++) {
                place(new BlockPos(x, y, GATE_Z), Blocks.AIR);
            }
        }
        level.sendParticles(ParticleTypes.END_ROD, 0.5, 73.3, GATE_Z + 0.5, 32, 1.1, 0.85, 0.25, 0.03);
    }

    void showEcho(RelayTimeline.Frame frame, boolean synced) {
        level.sendParticles(ECHO, frame.x(), frame.y() + 1.6, frame.z(), 5, 0.15, 0.13, 0.15, 0);
        level.sendParticles(ECHO, frame.x(), frame.y() + 1.12, frame.z(), 6, 0.25, 0.28, 0.25, 0);
        level.sendParticles(ParticleTypes.SCULK_SOUL, frame.x(), frame.y() + 0.35, frame.z(), 2, 0.12, 0.18, 0.12, 0.02);
        if (synced) {
            level.sendParticles(GOLD, GOLD_PLATE.getX() + 0.5, 72.4, GOLD_PLATE.getZ() + 0.5, 5, 0.27, 0.2, 0.27, 0);
        }
    }

    static boolean onPlate(ServerPlayer player, BlockPos plate) {
        return player.onGround() && player.blockPosition().equals(plate);
    }

    static boolean atExit(ServerPlayer player) {
        return player.onGround() && player.blockPosition().equals(EXIT);
    }

    private void place(BlockPos position, Block block) {
        level.setBlock(position, block.defaultBlockState(), Block.UPDATE_CLIENTS);
    }
}
