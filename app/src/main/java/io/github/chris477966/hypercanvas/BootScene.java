package io.github.chris477966.hypercanvas;

import android.content.Context;
import android.os.UserManager;
import java.io.*;
import java.nio.file.*;

final class BootScene {
    static File copy(Context c) {
        return new File(c.createDeviceProtectedStorageContext().getFilesDir(),"boot.zip");
    }
    static File active(Context c) {
        if(c.getSystemService(UserManager.class).isUserUnlocked())
            return new File(c.getFilesDir(),"current.zip");
        return copy(c);
    }
    static void save(Context c,File current,boolean enable) throws IOException {
        File dest=copy(c);
        if(!enable){ Files.deleteIfExists(dest.toPath()); return; }
        File tmp=new File(dest.getParentFile(),"boot.tmp");
        try {
            Files.copy(current.toPath(),tmp.toPath(),StandardCopyOption.REPLACE_EXISTING);
            Files.move(tmp.toPath(),dest.toPath(),StandardCopyOption.ATOMIC_MOVE,StandardCopyOption.REPLACE_EXISTING);
        } finally { tmp.delete(); }
    }
}
