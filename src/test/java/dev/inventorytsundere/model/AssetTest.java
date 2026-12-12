package dev.inventorytsundere.model;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.util.*;

class AssetTest {
    @Test void atlasHasFortyNonEmptyTransparentAnimationFrames() throws Exception {
        try(var in=getClass().getResourceAsStream("/assets/inventory_tsundere/textures/gui/tsundere.png")) {
            assertNotNull(in); BufferedImage a=ImageIO.read(in);
            assertEquals(384,a.getWidth()); assertEquals(240,a.getHeight());
            assertTrue(a.getColorModel().hasAlpha());
            for(int r=0;r<5;r++) {
                Set<Integer> hashes=new HashSet<>();
                for(int c=0;c<8;c++) {
                    int[] px=a.getRGB(c*48,r*48,48,48,null,0,48);
                    hashes.add(Arrays.hashCode(px));
                    long nonempty=Arrays.stream(px).filter(p->(p>>>24)!=0).count();
                    assertTrue(nonempty>100 && nonempty<1700);
                }
                assertTrue(hashes.size()>=2,"Animation row "+r+" must move.");
            }
        }
    }
}
