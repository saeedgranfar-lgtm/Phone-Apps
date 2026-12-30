import com.android.aapt.Resources.*;
import java.nio.file.*;

/** Rewrites versionCode / versionName in an app bundle's proto manifest (base/manifest/AndroidManifest.xml).
 *  java -cp bundletool.jar:. SetVersion manifest.pb 38 1.33 */
public class SetVersion {
    public static void main(java.lang.String[] a) throws Exception {
        Path p = Paths.get(a[0]);
        int code = Integer.parseInt(a[1]);
        java.lang.String name = a[2];
        XmlNode root = XmlNode.parseFrom(Files.readAllBytes(p));
        XmlElement.Builder el = root.getElement().toBuilder();
        boolean c = false, n = false;
        for (int i = 0; i < el.getAttributeCount(); i++) {
            XmlAttribute at = el.getAttribute(i);
            if (at.getName().equals("versionCode")) {
                System.out.println("versionCode was " + at.getValue());
                el.setAttribute(i, at.toBuilder().setValue(Integer.toString(code))
                        .setCompiledItem(at.getCompiledItem().toBuilder()
                                .setPrim(at.getCompiledItem().getPrim().toBuilder().setIntDecimalValue(code))));
                c = true;
            } else if (at.getName().equals("versionName")) {
                System.out.println("versionName was " + at.getValue());
                XmlAttribute.Builder b = at.toBuilder().setValue(name);
                if (at.hasCompiledItem() && at.getCompiledItem().hasStr())
                    b.setCompiledItem(at.getCompiledItem().toBuilder()
                            .setStr(at.getCompiledItem().getStr().toBuilder().setValue(name)));
                el.setAttribute(i, b);
                n = true;
            }
        }
        if (!c || !n) throw new RuntimeException("version attributes not found");
        Files.write(p, root.toBuilder().setElement(el).build().toByteArray());
        System.out.println("now " + code + " / " + name);
    }
}
