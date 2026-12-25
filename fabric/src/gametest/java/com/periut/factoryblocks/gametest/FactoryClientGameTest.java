package com.periut.factoryblocks.gametest;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;

/** Screenshots the 3x3 patterns from all six sides, and every block. Look at them; nothing is compared. */
public class FactoryClientGameTest implements FabricClientGameTest {
    @Override
    public void runTest(ClientGameTestContext context) {
        try (TestSingleplayerContext world = context.worldBuilder().create()) {
            var server = world.getServer();
            server.runCommand("gamemode creative @a");
            server.runCommand("time set noon");
            server.runCommand("gamerule spawn_mobs false");
            server.runCommand("effect give @a minecraft:night_vision infinite 0 true");
            context.getInput().pressKey(options -> options.keyToggleGui);
            context.waitTicks(40);
            for (String block : new String[]{"hex", "large_plating", "old_vents"}) {
                // A 6x6x6 cube straddling x=0 and z=0, hanging in the air.
                server.runCommand("fill -3 120 -3 2 125 2 factory_blocks:" + block);
                view(context, world, block + "_north", 0, 121.5, -10, 0, 0);
                view(context, world, block + "_south", 0, 121.5, 10, 180, 0);
                view(context, world, block + "_west", -10, 121.5, 0, -90, 0);
                view(context, world, block + "_east", 10, 121.5, 0, 90, 0);
                view(context, world, block + "_up", 0, 131, 0, 0, 90);
                view(context, world, block + "_down", 0, 112, 0, 0, -90);
                server.runCommand("fill -3 120 -3 2 125 2 air");
            }
            String[] rows = {"factory rust vrust srust wireframe pwireframe hazard hazardo circuit metalbox gcircuit pgcircuit grinder",
                    "old_vents rust_plates bcircuit ice mosaic bwireframe rusty_scaffold caution large_pipes small_pipes vent gvent insulation",
                    "gears cables rust_bplates grate rgrate hex wgpanel wopanel sturdy megacell exhaust engineer scaffold",
                    "piping large_plating fan_side fan_on fan_four_on fan_malfunction_on fan fan_four fan_malfunction factory_stairs hex_slab metalbox_stairs megacell_slab"};
            for (int row = 0; row < rows.length; row++) {
                String[] names = rows[row].split(" ");
                for (int i = 0; i < names.length; i++) {
                    server.runCommand("setblock " + (12 - i * 2) + " " + (127 - row * 2) + " 0 factory_blocks:" + names[i]);
                }
            }
            server.runCommand("setblock 1 119 0 factory_blocks:medium_fan[part=1,facing=north]");
            server.runCommand("setblock 2 119 0 factory_blocks:medium_fan[part=2,facing=north]");
            server.runCommand("setblock 1 120 0 factory_blocks:medium_fan[part=3,facing=north]");
            server.runCommand("setblock 2 120 0 factory_blocks:medium_fan[part=4,facing=north]");
            view(context, world, "all_blocks", 0, 121, -15, 0, 0);
            view(context, world, "medium_fan", 2, 119, -4, 0, 0);
        }
    }

    private static void view(ClientGameTestContext context, TestSingleplayerContext world, String name,
                             double x, double feet, double z, int yaw, int pitch) {
        // Flying keeps the camera where it is put.
        world.getServer().runOnServer(server -> {
            var player = server.getPlayerList().getPlayers().get(0);
            player.getAbilities().flying = true;
            player.onUpdateAbilities();
        });
        world.getServer().runCommand("tp @a " + x + " " + feet + " " + z + " " + yaw + " " + pitch);
        context.waitTicks(30);
        context.takeScreenshot(name);
    }
}
