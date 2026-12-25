// ------------------------------------------------------------------------------------------------
//
// SG Craft - Railcraft integration
//
// ------------------------------------------------------------------------------------------------

package gcewing.sg.compat;

import net.minecraft.entity.item.EntityMinecart;

import gcewing.sg.BaseSubsystem;
import mods.railcraft.api.carts.CartTools;
import mods.railcraft.api.carts.ILinkageManager;

public class RailcraftIntegration extends BaseSubsystem {

    // Railcraft finds linked carts by UUID, and areLinked() registers the live carts it is given.
    // Without this, a train would miss newCart until its first update and could be unlinked.
    public void replaceCart(EntityMinecart oldCart, EntityMinecart newCart) {
        ILinkageManager manager = CartTools.getLinkageManager(newCart.worldObj);
        if (manager != null) manager.areLinked(newCart, oldCart);
    }

}
