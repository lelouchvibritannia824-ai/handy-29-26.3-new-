
package de.taschenhandy;

import com.mojang.blaze3d.platform.NativeImage;
import net.minecraft.client.renderer.texture.DynamicTexture;

import java.util.function.Supplier;

/** Textur fuer das Taschenhandy. */
final class Smooth extends DynamicTexture {

    Smooth(Supplier<String> name, NativeImage image) {
        super(name, image);
    }
}
