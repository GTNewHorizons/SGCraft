// ------------------------------------------------------------------------------------------------
//
// SG Craft - Stargate block
//
// ------------------------------------------------------------------------------------------------

package gcewing.sg.blocks;

import net.minecraft.block.material.Material;
import net.minecraft.client.renderer.texture.IIconRegister;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.IIcon;
import net.minecraft.world.World;

import org.joml.Vector3d;
import org.joml.Vector3i;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import gcewing.sg.BaseModel;
import gcewing.sg.blocks.base.BaseBlock;
import gcewing.sg.interfaces.IBlockState;
import gcewing.sg.interfaces.ISGBlock;
import gcewing.sg.tileentities.SGBaseTE;
import gcewing.sg.utils.Face;
import gcewing.sg.utils.ModelSpec;
import gcewing.sg.utils.Trans3;

public abstract class SGBlock<TE extends TileEntity> extends BaseBlock<TE> implements ISGBlock {

    @SideOnly(Side.CLIENT)
    private IIcon[][] faceIcons;

    public SGBlock(Material material, Class<TE> teClass) {
        super(material, teClass);
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void registerBlockIcons(IIconRegister register) {
        super.registerBlockIcons(register);
        IIcon[][] icons = new IIcon[16][6];
        Vector3i origin = new Vector3i();
        Vector3d normal = new Vector3d();
        for (int meta = 0; meta < icons.length; meta++) {
            IBlockState state = getStateFromMeta(meta);
            ModelSpec spec = getModelSpec(state);
            if (spec == null || !(mod.getModel(spec.modelName) instanceof BaseModel model)) continue;

            // Both gate blocks encode their orientation and variant entirely in metadata.
            Trans3 transform = localToGlobalTransformation(null, origin, state, new Vector3d());
            for (Face face : model.faces) {
                double[] vertex = face.vertices[0];
                transform.v(vertex[3], vertex[4], vertex[5], normal);
                int side = Trans3.facing(normal).ordinal();
                String name = spec.textureNames[face.texture];
                icons[meta][side] = register.registerIcon(mod.resourceLocation(name).toString());
            }
        }
        faceIcons = icons;
    }

    @Override
    @SideOnly(Side.CLIENT)
    public IIcon getIcon(int side, int meta) {
        if (faceIcons != null && side >= 0 && side < 6) {
            IIcon icon = faceIcons[meta & 15][side];
            if (icon != null) return icon;
        }
        return super.getIcon(side, meta);
    }

    @Override
    public boolean removedByPlayer(World world, EntityPlayer player, int x, int y, int z) {
        if (player.capabilities.isCreativeMode && isConnected(world, new Vector3i(x, y, z))) {
            if (world.isRemote) SGBaseTE.sendChatMessage(player, "Disconnect stargate before breaking");
            return false;
        }
        return super.removedByPlayer(world, player, x, y, z);
    }

    boolean isConnected(World world, Vector3i pos) {
        SGBaseTE bte = getBaseTE(world, pos);
        return bte != null && bte.isConnected();
    }

}
