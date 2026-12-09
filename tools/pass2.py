#!/usr/bin/env python3
"""Second mechanical pass over the converted sources (idempotent): import remaps to the
1.12 compat shims + common 1.16 -> 1.12 method renames. Usage: python3 tools/pass2.py [files...]"""
import os, re, sys

P = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
SRC = f'{P}/src/main/java/cd4017be/rs_ctr2'

IMPORTS = {
    'com.mojang.blaze3d.matrix.MatrixStack': 'cd4017be.rs_ctr2.lib.compat.MatrixStack',
    'com.mojang.blaze3d.matrix.MatrixStack.Entry': 'cd4017be.rs_ctr2.lib.compat.MatrixStack.Entry',
    'com.mojang.blaze3d.vertex.IVertexBuilder': 'cd4017be.rs_ctr2.lib.compat.IVertexBuilder',
    'net.minecraft.client.renderer.IRenderTypeBuffer': 'cd4017be.rs_ctr2.lib.compat.IRenderTypeBuffer',
    'net.minecraft.client.renderer.RenderType': 'cd4017be.rs_ctr2.lib.compat.RenderType',
    'net.minecraft.util.math.vector.Matrix4f': 'cd4017be.rs_ctr2.lib.compat.Matrix4f',
    'net.minecraft.util.math.vector.Matrix3f': 'cd4017be.rs_ctr2.lib.compat.Matrix3f',
    'net.minecraft.util.math.vector.Vector3f': 'cd4017be.rs_ctr2.lib.compat.Vector3f',
    'net.minecraft.util.math.vector.Vector4f': 'cd4017be.rs_ctr2.lib.compat.Vector4f',
    'net.minecraft.util.math.vector.Quaternion': 'cd4017be.rs_ctr2.lib.compat.Quaternion',
    'net.minecraft.inventory.container.ContainerType': 'cd4017be.rs_ctr2.lib.container.ContainerType',
    'net.minecraft.inventory.container.INamedContainerProvider': 'cd4017be.rs_ctr2.lib.container.INamedContainerProvider',
    'net.minecraft.inventory.container.Container': 'net.minecraft.inventory.Container',
    'net.minecraft.inventory.container.Slot': 'net.minecraft.inventory.Slot',
    'net.minecraft.inventory.container.ClickType': 'net.minecraft.inventory.ClickType',
    'net.minecraft.inventory.container.IContainerListener': 'net.minecraft.inventory.IContainerListener',
    'net.minecraftforge.eventbus.api.SubscribeEvent': 'net.minecraftforge.fml.common.eventhandler.SubscribeEvent',
    'net.minecraftforge.eventbus.api.EventPriority': 'net.minecraftforge.fml.common.eventhandler.EventPriority',
    'net.minecraft.client.renderer.model.BakedQuad': 'net.minecraft.client.renderer.block.model.BakedQuad',
    'net.minecraft.client.renderer.model.IBakedModel': 'net.minecraft.client.renderer.block.model.IBakedModel',
    'net.minecraft.client.renderer.model.ModelResourceLocation': 'net.minecraft.client.renderer.block.model.ModelResourceLocation',
    'net.minecraft.client.renderer.model.ItemCameraTransforms': 'net.minecraft.client.renderer.block.model.ItemCameraTransforms',
    'net.minecraft.client.renderer.model.ItemCameraTransforms.TransformType': 'net.minecraft.client.renderer.block.model.ItemCameraTransforms.TransformType',
    'net.minecraftforge.fml.client.gui.GuiUtils': 'net.minecraftforge.fml.client.config.GuiUtils',
    'com.mojang.blaze3d.systems.RenderSystem': 'net.minecraft.client.renderer.GlStateManager',
    'net.minecraft.fluid.Fluid': 'net.minecraftforge.fluids.Fluid',
    'net.minecraft.util.Direction.Axis': 'net.minecraft.util.EnumFacing.Axis',
    'net.minecraft.client.renderer.texture.AtlasTexture': 'net.minecraft.client.renderer.texture.TextureMap',
    'net.minecraftforge.common.util.Constants.NBT': 'net.minecraftforge.common.util.Constants.NBT',
    'net.minecraft.util.math.vector.Vector2f': 'net.minecraft.util.math.Vec2f',
    'net.minecraftforge.common.ForgeConfigSpec.ConfigValue': 'cd4017be.rs_ctr2.lib.config.ModConfig.ConfigValue',
    'net.minecraftforge.common.ForgeConfigSpec.IntValue': 'cd4017be.rs_ctr2.lib.config.ModConfig.IntValue',
    'net.minecraftforge.common.ForgeConfigSpec.DoubleValue': 'cd4017be.rs_ctr2.lib.config.ModConfig.DoubleValue',
    'net.minecraftforge.common.ForgeConfigSpec.BooleanValue': 'cd4017be.rs_ctr2.lib.config.ModConfig.BooleanValue',
    'net.minecraftforge.common.ForgeConfigSpec.Builder': 'cd4017be.rs_ctr2.lib.config.ModConfig.Builder',
    'net.minecraftforge.fml.config.ModConfig.Type': 'cd4017be.rs_ctr2.lib.config.ModConfig.Type',
    'net.minecraftforge.event.TickEvent.ServerTickEvent': 'net.minecraftforge.fml.common.gameevent.TickEvent.ServerTickEvent',
    'net.minecraftforge.event.TickEvent.Phase': 'net.minecraftforge.fml.common.gameevent.TickEvent.Phase',
    'net.minecraftforge.event.TickEvent': 'net.minecraftforge.fml.common.gameevent.TickEvent',
    'net.minecraft.util.IStringSerializable': 'net.minecraft.util.IStringSerializable',
    'net.minecraft.client.gui.widget.button.Button': None,
    'net.minecraft.util.IReorderingProcessor': None,
    'net.minecraft.client.gui.DialogTexts': None,
    'net.minecraftforge.common.util.LazyOptional': None,
    'net.minecraftforge.client.model.data.EmptyModelData': None,
    'net.minecraftforge.client.model.data.IModelData': 'cd4017be.rs_ctr2.lib.render.model.ModelData',
    'net.minecraftforge.client.model.data.ModelDataMap': None,
    'net.minecraftforge.client.model.data.ModelProperty': None,
    'net.minecraftforge.fml.network.NetworkHooks': None,
    'net.minecraftforge.fml.loading.FMLLoader': None,
    'net.minecraftforge.fml.loading.FMLPaths': None,
    'net.minecraftforge.common.ForgeConfigSpec': None,
    'net.minecraft.util.math.shapes.VoxelShape': None,
    'net.minecraft.util.math.shapes.VoxelShapes': None,
    'net.minecraft.util.math.shapes.ISelectionContext': None,
    'net.minecraft.util.math.shapes.*': None,
    'net.minecraft.tileentity.TileEntityType': None,
    'net.minecraft.tileentity.TileEntityType.Builder': None,
    'net.minecraft.block.AbstractBlock.Properties': None,
    'net.minecraftforge.common.ToolType': None,
    'net.minecraft.world.chunk.ChunkStatus': None,
    'net.minecraft.fluid.Fluids': None,
    'net.minecraftforge.fluids.FluidAttributes': None,
    'net.minecraftforge.fml.client.registry.ClientRegistry': None,
    'net.minecraft.client.gui.ScreenManager': None,
    'net.minecraftforge.common.extensions.IForgeContainerType': None,
    'net.minecraftforge.event.RegistryEvent.Register': 'net.minecraftforge.event.RegistryEvent.Register',
    'net.minecraftforge.api.distmarker.OnlyIn': 'net.minecraftforge.fml.relauncher.SideOnly',
    'net.minecraftforge.api.distmarker.Dist': 'net.minecraftforge.fml.relauncher.Side',
    'net.minecraft.client.renderer.model.*': 'net.minecraft.client.renderer.block.model.*',
    'net.minecraft.util.math.vector.*': 'cd4017be.rs_ctr2.lib.compat.*',
    'net.minecraft.util.text.IFormattableTextComponent': 'net.minecraft.util.text.ITextComponent',
    'net.minecraft.util.text.Style': 'net.minecraft.util.text.Style',
    'org.lwjgl.glfw.GLFW': 'org.lwjgl.input.Keyboard',
}

METHODS = [
    # containers / slots
    (r'\bthis\.slots\b', 'this.inventorySlots'), (r'(?<![\w.])slots\.get\(', 'inventorySlots.get('),
    (r'(?<![\w.])slots\.size\(\)', 'inventorySlots.size()'),
    (r'\.containerId\b', '.windowId'), (r'(?<![\w.])containerId\b', 'windowId'),
    (r'\.containerMenu\b', '.openContainer'),
    (r'\.addSlot\(', '.addSlotToContainer('), (r'(?<![\w.])addSlot\(', 'addSlotToContainer('),
    (r'\bmoveItemStackTo\(', 'mergeItemStack('),
    (r'\bquickMoveStack\(', 'transferStackInSlot('),
    (r'\bbroadcastChanges\(\)', 'detectAndSendChanges()'),
    (r'\bstillValid\(', 'canInteractWith('),
    (r'\.getItem\(\)\.isEmpty\(\)', '.getStack().isEmpty()'),
    (r'\bslot\.getItem\(\)', 'slot.getStack()'), (r'\bs\.getItem\(\)', 's.getStack()'),
    (r'\bslot\.set\(', 'slot.putStack('), (r'\bslot\.hasItem\(\)', 'slot.getHasStack()'),
    (r'\bslot\.mayPlace\(', 'slot.isItemValid('), (r'\bslot\.setChanged\(\)', 'slot.onSlotChanged()'),
    (r'\bslot\.mayPickup\(', 'slot.canTakeStack('), (r'\bslot\.getMaxStackSize\(', 'slot.getItemStackLimit('),
    (r'\.getMaxStackSize\(\)', '.getMaxStackSize()'),
    # item stacks
    (r'\bItemStack\.of\(', 'new ItemStack('), (r'\.sameItem\(', '.isItemEqual('),
    (r'\.isEmpty\(\)', '.isEmpty()'),
    (r'(\w+)\.getOrCreateTag\(\)', r'cd4017be.rs_ctr2.lib.util.NBTCompat.tag(\1)'),
    # nbt
    (r'\b(nbt|tag|compound|nbt1)\.getInt\(', r'\1.getInteger('),
    (r'\bINBTSerializable<NBTTagCompound>', 'INBTSerializable<NBTTagCompound>'),
    # world / player / misc
    (r'\.isRemoved\(\)', '.isInvalid()'), (r'\.getBlockPos\(\)', '.getPos()'),
    (r'\.getLevel\(\)', '.getWorld()'),
    (r'\.inventory\.selected\b', '.inventory.currentItem'),
    (r'\.isAlive\(\)', '.isEntityAlive()'),
    (r'\bpos\.asLong\(\)', 'pos.toLong()'), (r'BlockPos\.of\(', 'BlockPos.fromLong('),
    (r'\.defaultBlockState\(\)', '.getDefaultState()'),
    (r'\.getValue\(', '.getValue('), (r'\.setValue\(', '.withProperty('),
    (r'\.canOcclude\(\)', '.isOpaqueCube()'),
    (r'\.getFluid\(\)\.getAttributes\(\)', '.getFluid()'),
    (r'\bFluidStack\.EMPTY\b', 'null'),
    (r'\.getDescriptionId\(\)', '.getDescriptionId()'),
    (r'\.getString\(\)', '.getUnformattedText()'),
    (r'\bTextFormatting\b', 'TextFormatting'),
    (r'\bnew TextComponentString\(', 'new TextComponentString('),
    (r'\.getRegistryName\(\)\.toString\(\)', '.getRegistryName().toString()'),
    (r'\.getBlock\(\)\.getRegistryName', '.getBlock().getRegistryName'),
    (r'\bMinecraft\.getMinecraft\(\)\.font\b', 'Minecraft.getMinecraft().fontRenderer'),
    (r'\bmc\.font\b', 'mc.fontRenderer'), (r'\bfont\.lineHeight\b', 'font.FONT_HEIGHT'), (r'\bfr\.lineHeight\b', 'fr.FONT_HEIGHT'),
    (r'\b(font|fr|fontRenderer)\.width\(', r'\1.getStringWidth('),
    (r'\bNBTTag(Byte|Short|Int|Long|Float|Double|String)\.valueOf\(', r'new NBTTag\1('),
    (r'\(\((NBTPrimitive|NBTTagByte|NBTTagShort|NBTTagInt|NBTTagLong|NBTTagFloat|NBTTagDouble)\)(\w+)\)\.getAs(Byte|Short|Int|Long|Float|Double)\(\)', r'((\1)\2).get\3()'),
    (r'\.getAsByteArray\(\)', '.getByteArray()'), (r'\.getAsIntArray\(\)', '.getIntArray()'),
    (r'\(\(NBTTagString\)(\w+)\)\.getAsString\(\)', r'((NBTTagString)\1).getString()'),
    (r'\.isLoaded\(', '.isBlockLoaded('),
    (r'\.offset\((-?[\w.]+), (-?[\w.]+), (-?[\w.]+)\)', r'.add(\1, \2, \3)'),
    (r'\b(entity|player|e|p|placer)\.xRot\b', r'\1.rotationPitch'), (r'\b(entity|player|e|p|placer)\.yRot\b', r'\1.rotationYaw'),
    (r'\b(entity|placer)\.getDirection\(\)', r'\1.getHorizontalFacing()'),
    (r'\.getVertices\(\)', '.getVertexData()'),
    (r'\bEnumDyeColor\.getColor\(', 'cd4017be.rs_ctr2.lib.util.Utils.dyeColor('),
    (r'(\w+)\.getCapability\(([^()]*(?:\([^()]*\))?[^()]*)\)\.orElse\(', r'cd4017be.rs_ctr2.lib.compat.LazyOptional.of(\1, \2).orElse('),
    (r'\.getCount\(\)', '.getCount()'),
    (r'\b(nbt|tag|data|nbt1|stag|tag1|cnbt)\.put\(', r'\1.setTag('),
    (r'\b(nbt|tag|data|nbt1|stag|tag1|cnbt)\.contains\(', r'\1.hasKey('),
    (r'\b(nbt|tag|data|nbt1|stag|tag1|cnbt)\.remove\(', r'\1.removeTag('),
    (r'\b(nbt|tag|nbt1|stag|tag1|cnbt)\.get\(', r'\1.getTag('),
    (r'\b(nbt|tag|nbt1|cnbt)\.putLongArray\(', r'cd4017be.rs_ctr2.lib.util.NBTCompat.putLongArray(\1, '),
    (r'\b(nbt|tag|nbt1|cnbt)\.getLongArray\(', r'cd4017be.rs_ctr2.lib.util.NBTCompat.getLongArray(\1, '),
    (r'\.save\((\w+)\)', r'.writeToNBT(\1)'),
    (r'\bItemStack\.matches\(', 'ItemStack.areItemStacksEqual('), (r'\bItemStack\.isSame\(', 'ItemStack.areItemsEqual('),
    (r'\bItemStack\.isSameIgnoreDurability\(', 'ItemStack.areItemsEqualIgnoreDurability('),
    (r'\bItemStack\.tagMatches\(', 'ItemStack.areItemStackTagsEqual('),
    (r'(\w+)\.split\((\w+)\)', r'\1.splitStack(\2)'),
    (r'::sameItem\b', '::isItemEqual'),
    (r'\bworld\.getProfiler\(\)', 'world.profiler'),
    (r'\bprofiler\.push\(', 'profiler.startSection('), (r'\bprofiler\.pop\(\)', 'profiler.endSection()'), (r'\bprofiler\.popPush\(', 'profiler.endStartSection('),
    (r'\.inventory\.getCarried\(\)', '.inventory.getItemStack()'), (r'\.inventory\.setCarried\(', '.inventory.setItemStack('),
    (r'\b(inv|pinv|inventory)\.items\b', r'\1.mainInventory'),
    (r'\b(pinv|inv)\.selected\b', r'\1.currentItem'),
    (r'\b(pinv)\.getItem\(', r'\1.getStackInSlot('),
    (r'\.isCrouching\(\)', '.isSneaking()'),
    (r'\b(entity|player|ei|ie|e|living)\.get([XYZ])\(\)', lambda m: m.group(1)+'.pos'+m.group(2)),
    (r'\.setDefaultPickUpDelay\(\)', '.setDefaultPickupDelay()'),
    (r'\bItem\.getId\(', 'Item.getIdFromItem('), (r'\bItem\.byId\(', 'Item.getItemById('),
    (r'\bworld\.random\b', 'world.rand'),
    (r'\bgetMinecraft\(\)\.level\b', 'getMinecraft().world'), (r'\bmc\.level\b', 'mc.world'),
]


def fix(path):
    s = open(path).read()
    o = s
    for a, b in IMPORTS.items():
        pat = 'import ' + a + ';\n'
        pats = 'import static ' + a + '.'
        if b is None:
            s = s.replace(pat, '')
        else:
            s = s.replace(pat, 'import ' + b + ';\n')
    for a, b in METHODS:
        s = re.sub(a, b, s)
    # NBTTagList variables
    for v in set(re.findall(r'NBTTagList (\w+)\s*[=;:)]', s)):
        s = re.sub(r'\b' + v + r'\.size\(\)', v + '.tagCount()', s)
        s = re.sub(r'\b' + v + r'\.add\(', v + '.appendTag(', s)
        s = re.sub(r'\b' + v + r'\.getCompoundTag\(', v + '.getCompoundTagAt(', s)
        s = re.sub(r'\b' + v + r'\.getString\((\w+)\)', v + r'.getStringTagAt(\1)', s)
        s = re.sub(r'\b' + v + r'\.isEmpty\(\)', v + '.hasNoTags()', s)
    if s != o:
        open(path, 'w').write(s)
        return True
    return False


def main():
    files = sys.argv[1:]
    if not files:
        files = [os.path.join(d, f) for d, _, fs in os.walk(SRC) for f in fs if f.endswith('.java')]
    n = sum(fix(f) for f in files)
    print('changed', n)


if __name__ == '__main__':
    main()
