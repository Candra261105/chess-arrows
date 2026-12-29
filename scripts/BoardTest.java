package org.chessarrows;
import java.awt.image.BufferedImage;
import java.nio.ByteBuffer;
import java.io.File;
import java.util.Arrays;
import javax.imageio.ImageIO;

class BoardTest {
    public static void main(String[] args)throws Exception {
        for(String path:args) {
            BufferedImage src=ImageIO.read(new File(path));
            for(int[] test:new int[][]{{1080,2400,0,550,1080},{1920,1080,740,90,889},{720,1600,32,321,651}}) {
                int w=test[0],h=test[1],x=test[2],y=test[3],s=test[4],stride=4*w+64;
                BufferedImage frame=new BufferedImage(w,h,BufferedImage.TYPE_INT_RGB);
                frame.createGraphics().drawImage(src,x,y,s,s,null);
                ByteBuffer pixels=ByteBuffer.allocate(stride*h);
                for(int j=0;j<h;j++)for(int i=0;i<w;i++)pixels.putInt(j*stride+i*4,frame.getRGB(i,j)<<8);
                int[] r=BoardFinder.locate(pixels,stride,w,h);
                System.out.println(new File(path).getName()+" "+Arrays.toString(r));
                if(r==null||Math.abs(r[0]-x)>3||Math.abs(r[1]-y)>3||Math.abs(r[2]-s)>3)throw new AssertionError();
            }
        }
        if(BoardFinder.locate(ByteBuffer.allocate(400*800*4),1600,400,800)!=null)throw new AssertionError();
    }
}
