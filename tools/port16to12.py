#!/usr/bin/env python3
"""Mechanical first pass: RedstoneControl2 + CD4017BE_lib (MC 1.16.5, mojmap) -> Forge 1.12.2 (MCP snapshot_20171003).
Relocates the bundled lib packages under cd4017be.rs_ctr2 so they never clash with the real
CD4017BE_lib 1.12.2 (cd4017be.lib / cd4017be.api) that Redstone Control 1 needs.
Only renames that are unambiguous are done here; the rest is fixed by hand against compile errors.
Run once: python3 tools/port16to12.py  (overwrites src/main/java/cd4017be/rs_ctr2 from upstream/)"""
import os, re, shutil

P = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
UP = f'{P}/upstream'
OUT = f'{P}/src/main/java/cd4017be/rs_ctr2'

PKG = [  # order matters
    ('cd4017be.api.grid', 'cd4017be.rs_ctr2.api.grid'),
    ('cd4017be.api.protect', 'cd4017be.rs_ctr2.api.protect'),
    ('cd4017be.lib', 'cd4017be.rs_ctr2.lib'),
    ('cd4017be.math', 'cd4017be.rs_ctr2.math'),
]

CLASSES = {  # simple-name renames (word boundary), with the import they need
    'Direction': ('EnumFacing', 'net.minecraft.util.EnumFacing'),
    'PlayerEntity': ('EntityPlayer', 'net.minecraft.entity.player.EntityPlayer'),
    'ServerPlayerEntity': ('EntityPlayerMP', 'net.minecraft.entity.player.EntityPlayerMP'),
    'ClientPlayerEntity': ('EntityPlayerSP', 'net.minecraft.client.entity.EntityPlayerSP'),
    'PlayerInventory': ('InventoryPlayer', 'net.minecraft.entity.player.InventoryPlayer'),
    'CompoundNBT': ('NBTTagCompound', 'net.minecraft.nbt.NBTTagCompound'),
    'ListNBT': ('NBTTagList', 'net.minecraft.nbt.NBTTagList'),
    'INBT': ('NBTBase', 'net.minecraft.nbt.NBTBase'),
    'LongArrayNBT': ('NBTTagLongArray', 'net.minecraft.nbt.NBTTagLongArray'),
    'IntArrayNBT': ('NBTTagIntArray', 'net.minecraft.nbt.NBTTagIntArray'),
    'ByteArrayNBT': ('NBTTagByteArray', 'net.minecraft.nbt.NBTTagByteArray'),
    'IntNBT': ('NBTTagInt', 'net.minecraft.nbt.NBTTagInt'),
    'LongNBT': ('NBTTagLong', 'net.minecraft.nbt.NBTTagLong'),
    'ShortNBT': ('NBTTagShort', 'net.minecraft.nbt.NBTTagShort'),
    'ByteNBT': ('NBTTagByte', 'net.minecraft.nbt.NBTTagByte'),
    'FloatNBT': ('NBTTagFloat', 'net.minecraft.nbt.NBTTagFloat'),
    'DoubleNBT': ('NBTTagDouble', 'net.minecraft.nbt.NBTTagDouble'),
    'StringNBT': ('NBTTagString', 'net.minecraft.nbt.NBTTagString'),
    'BlockState': ('IBlockState', 'net.minecraft.block.state.IBlockState'),
    'BlockRayTraceResult': ('RayTraceResult', 'net.minecraft.util.math.RayTraceResult'),
    'ActionResultType': ('EnumActionResult', 'net.minecraft.util.EnumActionResult'),
    'Hand': ('EnumHand', 'net.minecraft.util.EnumHand'),
    'ServerWorld': ('WorldServer', 'net.minecraft.world.WorldServer'),
    'ClientWorld': ('WorldClient', 'net.minecraft.client.multiplayer.WorldClient'),
    'TranslationTextComponent': ('TextComponentTranslation', 'net.minecraft.util.text.TextComponentTranslation'),
    'StringTextComponent': ('TextComponentString', 'net.minecraft.util.text.TextComponentString'),
    'Vector3d': ('Vec3d', 'net.minecraft.util.math.Vec3d'),
    'Vector3i': ('Vec3i', 'net.minecraft.util.math.Vec3i'),
    'ItemGroup': ('CreativeTabs', 'net.minecraft.creativetab.CreativeTabs'),
    'DyeColor': ('EnumDyeColor', 'net.minecraft.item.EnumDyeColor'),
    'LivingEntity': ('EntityLivingBase', 'net.minecraft.entity.EntityLivingBase'),
    'ItemEntity': ('EntityItem', 'net.minecraft.entity.item.EntityItem'),
    'EquipmentSlotType': ('EntityEquipmentSlot', 'net.minecraft.inventory.EntityEquipmentSlot'),
    'Rarity': ('EnumRarity', 'net.minecraft.item.EnumRarity'),
    'Screen': ('GuiScreen', 'net.minecraft.client.gui.GuiScreen'),
    'ContainerScreen': ('GuiContainer', 'net.minecraft.client.gui.inventory.GuiContainer'),
    'IBlockReader': ('IBlockAccess', 'net.minecraft.world.IBlockAccess'),
    'IWorldReader': ('IBlockAccess', 'net.minecraft.world.IBlockAccess'),
    'IBlockDisplayReader': ('IBlockAccess', 'net.minecraft.world.IBlockAccess'),
    'CraftingInventory': ('InventoryCrafting', 'net.minecraft.inventory.InventoryCrafting'),
    'Inventory': ('InventoryBasic', 'net.minecraft.inventory.InventoryBasic'),
    'BlockItem': ('ItemBlock', 'net.minecraft.item.ItemBlock'),
    'ITooltipFlag': ('ITooltipFlag', 'net.minecraft.client.util.ITooltipFlag'),
    'SUpdateTileEntityPacket': ('SPacketUpdateTileEntity', 'net.minecraft.network.play.server.SPacketUpdateTileEntity'),
    'PlayerContainer': ('ContainerPlayer', 'net.minecraft.inventory.ContainerPlayer'),
    'IProfiler': ('Profiler', 'net.minecraft.profiler.Profiler'),
}
# packages whose class names are identical in 1.12 but moved
MOVED = {
    'net.minecraft.inventory.container.Container': 'net.minecraft.inventory.Container',
    'net.minecraft.inventory.container.Slot': 'net.minecraft.inventory.Slot',
    'net.minecraft.inventory.container.ClickType': 'net.minecraft.inventory.ClickType',
    'net.minecraft.inventory.container.IContainerListener': 'net.minecraft.inventory.IContainerListener',
    'net.minecraft.client.renderer.model.BakedQuad': 'net.minecraft.client.renderer.block.model.BakedQuad',
    'net.minecraft.client.renderer.model.IBakedModel': 'net.minecraft.client.renderer.block.model.IBakedModel',
    'net.minecraft.client.renderer.model.ModelRotation': 'net.minecraft.client.renderer.block.model.ModelRotation',
    'net.minecraft.client.renderer.model.ModelResourceLocation': 'net.minecraft.client.renderer.block.model.ModelResourceLocation',
    'net.minecraft.client.renderer.model.ItemCameraTransforms': 'net.minecraft.client.renderer.block.model.ItemCameraTransforms',
    'net.minecraft.client.renderer.model.ItemOverrideList': 'net.minecraft.client.renderer.block.model.ItemOverrideList',
    'net.minecraft.client.renderer.vertex.DefaultVertexFormats': 'net.minecraft.client.renderer.vertex.DefaultVertexFormats',
    'net.minecraft.client.renderer.vertex.VertexFormat': 'net.minecraft.client.renderer.vertex.VertexFormat',
    'net.minecraft.util.math.MathHelper': 'net.minecraft.util.math.MathHelper',
    'net.minecraft.util.SoundEvent': 'net.minecraft.util.SoundEvent',
    'net.minecraft.util.SoundCategory': 'net.minecraft.util.SoundCategory',
    'net.minecraft.client.renderer.tileentity.TileEntityRenderer': 'net.minecraft.client.renderer.tileentity.TileEntitySpecialRenderer',
}

METHODS = [  # (regex, replacement) - only names that are unique enough
    (r'\.isClientSide\b', '.isRemote'),
    (r'\bworldPosition\b', 'pos'),
    (r'\blevel\.getBlockEntity\(', 'world.getTileEntity('),
    (r'\.getBlockEntity\(', '.getTileEntity('),
    (r'\blevel\b(?!\s*[=(])', 'world'),
    (r'\.from3DDataValue\(', '.getFront('),
    (r'\.get3DDataValue\(\)', '.getIndex()'),
    (r'\.get2DDataValue\(\)', '.getHorizontalIndex()'),
    (r'\.from2DDataValue\(', '.getHorizontal('),
    (r'\.getStepX\(\)', '.getFrontOffsetX()'),
    (r'\.getStepY\(\)', '.getFrontOffsetY()'),
    (r'\.getStepZ\(\)', '.getFrontOffsetZ()'),
    (r'\.getNormal\(\)', '.getDirectionVec()'),
    (r'\.relative\(', '.offset('),
    (r'\.putString\(', '.setString('),
    (r'\.putInt\(', '.setInteger('),
    (r'\.putLong\(', '.setLong('),
    (r'\.putByte\(', '.setByte('),
    (r'\.putShort\(', '.setShort('),
    (r'\.putBoolean\(', '.setBoolean('),
    (r'\.putFloat\(', '.setFloat('),
    (r'\.putDouble\(', '.setDouble('),
    (r'\.putIntArray\(', '.setIntArray('),
    (r'\.putByteArray\(', '.setByteArray('),
    (r'\.putUUID\(', '.setUniqueId('),
    (r'\.getUUID\(', '.getUniqueId('),
    (r'\.hasUUID\(', '.hasUniqueId('),
    (r'\.getCompound\(', '.getCompoundTag('),
    (r'\.getList\(', '.getTagList('),
    (r'\.getAllKeys\(\)', '.getKeySet()'),
    (r'\bNBT\.TAG_', 'NBT.TAG_'),
    (r'\.setChanged\(\)', '.markDirty()'),
    (r'\.getMainHandItem\(\)', '.getHeldItemMainhand()'),
    (r'\.getOffhandItem\(\)', '.getHeldItemOffhand()'),
    (r'\.getItemInHand\(', '.getHeldItem('),
    (r'\.setItemInHand\(', '.setHeldItem('),
    (r'\.isShiftKeyDown\(\)', '.isSneaking()'),
    (r'\.getEyePosition\(', '.getPositionEyes('),
    (r'\.getViewVector\(', '.getLook('),
    (r'\.displayClientMessage\(', '.sendStatusMessage('),
    (r'\.getGameTime\(\)', '.getTotalWorldTime()'),
    (r'\.addFreshEntity\(', '.spawnEntity('),
    (r'\.getTag\(\)', '.getTagCompound()'),
    (r'\.hasTag\(\)', '.hasTagCompound()'),
    (r'\.setTag\(', '.setTagCompound('),
    (r'\.getOrCreateTagElement\(', '.getOrCreateSubCompound('),
    (r'\.getTagElement\(', '.getSubCompound('),
    (r'\.getHoverName\(\)', '.getDisplayName()'),
    (r'\.writeUtf\(', '.writeString('),
    (r'\.readUtf\(\)', '.readString(32767)'),
    (r'\.readUtf\(', '.readString('),
    (r'\.writeNbt\(', '.writeCompoundTag('),
    (r'\.readNbt\(\)', '.readCompoundTag()'),
    (r'\.writeItem\(', '.writeItemStack('),
    (r'\.readItem\(\)', '.readItemStack()'),
    (r'\.getRegistryName\(\)', '.getRegistryName()'),
    (r'\.getNamespace\(\)', '.getResourceDomain()'),
    (r'\.getPath\(\)', '.getResourcePath()'),
    (r'\bMinecraft\.getInstance\(\)', 'Minecraft.getMinecraft()'),
    (r'\.getX\(\)', '.getX()'),
    (r'\.atLowerCornerOf\(', '.atLowerCornerOf('),
    (r'@OnlyIn\(Dist\.CLIENT\)', '@SideOnly(Side.CLIENT)'),
    (r'@OnlyIn\(Dist\.DEDICATED_SERVER\)', '@SideOnly(Side.SERVER)'),
    (r'\bActionResultType\.CONSUME\b', 'EnumActionResult.SUCCESS'),
    (r'\bEnumActionResult\.CONSUME\b', 'EnumActionResult.SUCCESS'),
    (r'\bHand\.MAIN_HAND\b', 'EnumHand.MAIN_HAND'),
    (r'\bHand\.OFF_HAND\b', 'EnumHand.OFF_HAND'),
    (r'\.consumesAction\(\)', ' != EnumActionResult.PASS'),
]

IMPORT_RE = re.compile(r'^import (static )?([\w.]+)(\.\*)?;\s*$', re.M)


def convert(src):
    for a, b in PKG:
        src = src.replace(a + '.', b + '.').replace(a + ';', b + ';')
    for a, b in MOVED.items():
        src = src.replace('import ' + a + ';', 'import ' + b + ';')
    need = set()
    for old, (new, imp) in CLASSES.items():
        # drop the old import line for this simple name
        src2 = re.sub(r'^import [\w.]+\.' + old + r';\s*\n', '', src, flags=re.M)
        if re.search(r'(?<![\w.])' + old + r'\b', src2):
            src2 = re.sub(r'(?<![\w.$"])' + old + r'\b(?!\s*\()' if old in ('Inventory', 'Screen', 'Hand') else r'(?<![\w.$"])' + old + r'\b', new, src2)
            need.add(imp)
        src = src2
    src = src.replace('import net.minecraftforge.api.distmarker.OnlyIn;', 'import net.minecraftforge.fml.relauncher.SideOnly;')
    src = src.replace('import net.minecraftforge.api.distmarker.Dist;', 'import net.minecraftforge.fml.relauncher.Side;')
    for a, b in METHODS:
        src = re.sub(a, b, src)
    if need:
        m = re.search(r'^package [\w.]+;\s*\n', src, re.M)
        ins = ''.join(f'import {i};\n' for i in sorted(need) if f'import {i};' not in src)
        src = src[:m.end()] + '\n' + ins + src[m.end():]
    return src


def main():
    if os.path.isdir(OUT):
        shutil.rmtree(OUT)
    n = 0
    for root, base in [(f'{UP}/rc2', OUT), (f'{UP}/lib/lib', f'{OUT}/lib'), (f'{UP}/lib/api', f'{OUT}/api'), (f'{UP}/lib/math', f'{OUT}/math')]:
        for d, _, fs in os.walk(root):
            for f in fs:
                if not f.endswith('.java'):
                    continue
                rel = os.path.relpath(f'{d}/{f}', root)
                dst = f'{base}/{rel}'
                os.makedirs(os.path.dirname(dst), exist_ok=True)
                with open(f'{d}/{f}') as fh:
                    s = fh.read()
                with open(dst, 'w') as fh:
                    fh.write(convert(s))
                n += 1
    print('converted', n, 'files')


if __name__ == '__main__':
    main()
