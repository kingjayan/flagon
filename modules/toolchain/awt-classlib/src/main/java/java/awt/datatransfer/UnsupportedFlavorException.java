package java.awt.datatransfer;

public class UnsupportedFlavorException extends Exception {
    public UnsupportedFlavorException(DataFlavor flavor) {
        super("the clipboard is not holding " + flavor);
    }
}
