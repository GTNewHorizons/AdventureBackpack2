package com.darkona.adventurebackpack.util;

import java.util.Arrays;

import javax.annotation.Nullable;

import net.minecraft.block.Block;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.ChunkCoordinates;
import net.minecraft.util.MathHelper;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;
import net.minecraftforge.common.util.BlockSnapshot;
import net.minecraftforge.common.util.ForgeDirection;
import net.minecraftforge.event.ForgeEventFactory;

import com.darkona.adventurebackpack.block.TileAdventureBackpack;
import com.darkona.adventurebackpack.init.ModBlocks;

public class CoordsUtils {

    private CoordsUtils() {}

    public static ChunkCoordinates findBlock2D(World world, int cX, int cY, int cZ, Block block, int range) {
        for (int i = cX - range; i <= cX + range; i++) {
            for (int j = cZ - range; j <= cZ + range; j++) {
                if (world.getBlock(i, cY, j) == block) {
                    return new ChunkCoordinates(i, cY, j);
                }
            }
        }
        return null;
    }

    public static ChunkCoordinates findBlock3D(World world, int cX, int cY, int cZ, Block block, int hRange,
            int vRange) {
        for (int i = (cY - vRange); i <= (cY + vRange); i++) {
            for (int j = (cX - hRange); j <= (cX + hRange); j++) {
                for (int k = (cZ - hRange); k <= (cZ + hRange); k++) {
                    if (world.getBlock(j, i, k) == block) {
                        return new ChunkCoordinates(j, i, k);
                    }
                }
            }
        }
        return null;
    }

    @Nullable
    private static ChunkCoordinates checkCoordsForBackpack(IBlockAccess world, int cX, int cY, int cZ) {
        return isAirOrReplaceable(world, cX, cY, cZ) ? new ChunkCoordinates(cX, cY, cZ) : null;
    }

    private static boolean isAirOrReplaceable(IBlockAccess world, int cX, int cY, int cZ) {
        return world.isAirBlock(cX, cY, cZ) || world.getBlock(cX, cY, cZ).isReplaceable(world, cX, cY, cZ);
    }

    private static ChunkCoordinates checkCoordsForPlayer(IBlockAccess world, int origX, int origZ, int cX, int cY,
            int cZ, boolean except) {
        LogHelper.info("Checking coordinates in X=" + cX + ", Y=" + cY + ", Z=" + cZ);
        if (except && world.isSideSolid(cX, cY - 1, cZ, ForgeDirection.UP, true)
                && world.isAirBlock(cX, cY, cZ)
                && world.isAirBlock(cX, cY + 1, cZ)
                && !areCoordinatesTheSame2D(origX, origZ, cX, cZ)) {
            LogHelper.info("Found spot with the exception of the origin point");
            return new ChunkCoordinates(cX, cY, cZ);
        }
        if (!except && world.isSideSolid(cX, cY - 1, cZ, ForgeDirection.UP, true)
                && world.isAirBlock(cX, cY, cZ)
                && world.isAirBlock(cX, cY + 1, cZ)) {
            LogHelper.info("Found spot without exceptions");
            return new ChunkCoordinates(cX, cY, cZ);
        }
        return null;
    }

    /**
     * Gets you the nearest Empty Chunk Coordinates, free of charge! Looks in two dimensions and finds a block that a:
     * can have stuff placed on it and b: has space above it. This is a spiral search, will begin at close range and
     * move out.
     *
     * @param world  The world object.
     * @param origX  Original cX coordinate
     * @param origZ  Original cZ coordinate
     * @param cX     Moving cX coordinate, should be the same as origX when called.
     * @param cY     cY coordinate, does not move.
     * @param cZ     Moving cZ coordinate, should be the same as origZ when called.
     * @param radius The radius of the search. If set to high numbers, will create a ton of lag
     * @param except Wether to include the origin of the search as a valid block.
     * @param steps  Number of steps of the recursive recursiveness that recurses through the recursion. It is the first
     *               size of the spiral, should be one (1) always at the first call.
     * @param pass   Pass switch for the witchcraft I can't quite explain. Set to 0 always at the beginning.
     * @param type   True = for player, False = for backpack
     * @return The coordinates of the block in the chunk of the world of the game of the server of the owner of the
     *         computer, where you can place something above it.
     */
    public static ChunkCoordinates getNearestEmptyChunkCoordinatesSpiral(IBlockAccess world, int origX, int origZ,
            int cX, int cY, int cZ, int radius, boolean except, int steps, byte pass, boolean type) {
        // Spiral search, because I'm awesome :)
        // This is so the backpack tries to get placed near the death point first
        // And then goes looking farther away at each step
        // Steps mod 2 == 0 => cX++, cZ--
        // Steps mod 2 == 1 => cX--, cZ++

        if (steps >= radius) return null;
        int i = cX, j = cZ;
        if (steps % 2 == 0) {
            if (pass == 0) {
                for (; i <= cX + steps; i++) {
                    ChunkCoordinates coords = type ? checkCoordsForPlayer(world, origX, origZ, cX, cY, cZ, except)
                            : checkCoordsForBackpack(world, cX, cY, cZ);
                    if (coords != null) {
                        return coords;
                    }
                }
                pass++;
                return getNearestEmptyChunkCoordinatesSpiral(
                        world,
                        origX,
                        origZ,
                        i,
                        cY,
                        j,
                        radius,
                        except,
                        steps,
                        pass,
                        type);
            }
            if (pass == 1) {
                for (; j >= cZ - steps; j--) {
                    ChunkCoordinates coords = type ? checkCoordsForPlayer(world, origX, origZ, cX, cY, cZ, except)
                            : checkCoordsForBackpack(world, cX, cY, cZ);
                    if (coords != null) {
                        return coords;
                    }
                }
                pass--;
                steps++;
                return getNearestEmptyChunkCoordinatesSpiral(
                        world,
                        origX,
                        origZ,
                        i,
                        cY,
                        j,
                        radius,
                        except,
                        steps,
                        pass,
                        type);
            }
        }

        if (steps % 2 == 1) {
            if (pass == 0) {
                for (; i >= cX - steps; i--) {
                    ChunkCoordinates coords = type ? checkCoordsForPlayer(world, origX, origZ, cX, cY, cZ, except)
                            : checkCoordsForBackpack(world, cX, cY, cZ);
                    if (coords != null) {
                        return coords;
                    }
                }
                pass++;
                return getNearestEmptyChunkCoordinatesSpiral(
                        world,
                        origX,
                        origZ,
                        i,
                        cY,
                        j,
                        radius,
                        except,
                        steps,
                        pass,
                        type);
            }
            if (pass == 1) {
                for (; j <= cZ + steps; j++) {
                    ChunkCoordinates coords = type ? checkCoordsForPlayer(world, origX, origZ, cX, cY, cZ, except)
                            : checkCoordsForBackpack(world, cX, cY, cZ);
                    if (coords != null) {
                        return coords;
                    }
                }
                pass--;
                steps++;
                return getNearestEmptyChunkCoordinatesSpiral(
                        world,
                        origX,
                        origZ,
                        i,
                        cY,
                        j,
                        radius,
                        except,
                        steps,
                        pass,
                        type);
            }
        }

        return null;
    }

    public static int[] canDeploySleepingBag(World world, EntityPlayer player, int cX, int cY, int cZ, boolean isTile) {
        int switchBy = -1;
        if (isTile) {
            TileAdventureBackpack te = (TileAdventureBackpack) world.getTileEntity(cX, cY, cZ);
            if (!te.isSleepingBagDeployed()) switchBy = world.getBlockMetadata(cX, cY, cZ) & 3;
        } else {
            int playerDirection = MathHelper.floor_double((double) ((player.rotationYaw * 4F) / 360F) + 0.5D) & 3;
            int[] tileSequence = { 2, 3, 0, 1 };
            for (int i = 0; i < tileSequence.length; i++) // converts to use isTile format
            {
                if (playerDirection == i) {
                    switchBy = tileSequence[i];
                    break;
                }
            }
        }
        return getDirectionAndCoordsForSleepingBag(switchBy, world, cX, cY, cZ);
    }

    private static int[] getDirectionAndCoordsForSleepingBag(int switchBy, World world, int cX, int cY, int cZ) {
        int direction = -1;
        switch (switchBy) {
            case 0:
                --cZ;
                if (isAirAboveSolid(world, cX, cY, cZ) && isAirAboveSolid(world, cX, cY, cZ - 1)) direction = 2;
                break;
            case 1:
                ++cX;
                if (isAirAboveSolid(world, cX, cY, cZ) && isAirAboveSolid(world, cX + 1, cY, cZ)) direction = 3;
                break;
            case 2:
                ++cZ;
                if (isAirAboveSolid(world, cX, cY, cZ) && isAirAboveSolid(world, cX, cY, cZ + 1)) direction = 0;
                break;
            case 3:
                --cX;
                if (isAirAboveSolid(world, cX, cY, cZ) && isAirAboveSolid(world, cX - 1, cY, cZ)) direction = 1;
                break;
            default:
                break;
        }
        return new int[] { direction, cX, cY, cZ };
    }

    private static boolean isAirAboveSolid(World world, int cX, int cY, int cZ) {
        return world.isAirBlock(cX, cY, cZ) && world.getBlock(cX, cY - 1, cZ).getMaterial().isSolid();
    }

    public static boolean spawnSleepingBag(EntityPlayer player, World world, int meta, int cX, int cY, int cZ) {
        Block sleepingBag = ModBlocks.blockSleepingBag;
        int headX = cX;
        int headZ = cZ;
        switch (meta & 3) {
            case 0:
                ++headZ;
                break;
            case 1:
                --headX;
                break;
            case 2:
                --headZ;
                break;
            case 3:
                ++headX;
                break;
        }
        if (!world.canMineBlock(player, cX, cY, cZ) || !world.canMineBlock(player, headX, cY, headZ)) return false;

        BlockSnapshot foot = BlockSnapshot.getBlockSnapshot(world, cX, cY, cZ);
        BlockSnapshot head = BlockSnapshot.getBlockSnapshot(world, headX, cY, headZ);
        if (!world.setBlock(cX, cY, cZ, sleepingBag, meta, 2)) return false;

        // same event as placing a bed, plus one for the head since claims only look at the first block. The blocks
        // around only hear about it once it's allowed
        if (!world.setBlock(headX, cY, headZ, sleepingBag, meta + 8, 2)
                || ForgeEventFactory.onPlayerMultiBlockPlace(player, Arrays.asList(foot, head), ForgeDirection.UP)
                        .isCanceled()
                || ForgeEventFactory.onPlayerBlockPlace(player, head, ForgeDirection.UP).isCanceled()) {
            head.restore(true, false);
            foot.restore(true, false);
            return false;
        }
        world.notifyBlockChange(cX, cY, cZ, foot.getReplacedBlock());
        world.notifyBlockChange(headX, cY, headZ, head.getReplacedBlock());

        world.playSoundAtEntity(player, Block.soundTypeCloth.func_150496_b(), 0.5f, 1.0f);
        return true;
    }

    /**
     * Compares two coordinates.
     *
     * @param cX1 First coordinate X.
     * @param cY1 First coordinate Y.
     * @param cZ1 First coordinate Z.
     * @param cX2 Second coordinate X.
     * @param cY2 Second coordinate Y.
     * @param cZ2 Second coordinate Z.
     * @return true if both coordinates are the same
     */
    private static boolean areCoordinatesTheSame(int cX1, int cY1, int cZ1, int cX2, int cY2, int cZ2) {
        return (cX1 == cX2 && cY1 == cY2 && cZ1 == cZ2);
    }

    private static boolean areCoordinatesTheSame2D(int cX1, int cZ1, int cX2, int cZ2) {
        return (cX1 == cX2 && cZ1 == cZ2);
    }
}
