package com.termux.rehan;

import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.webkit.MimeTypeMap;
import android.widget.Toast;

import androidx.core.content.FileProvider;

import java.io.File;

public class FileOpenerHelper {

    public static void openFile(Context ctx, File file) {
        if (file == null || !file.exists()) return;
        String name = file.getName().toLowerCase();
        if (isTextCodeFile(name)) {
            Intent i = new Intent(ctx, CodeEditorActivity.class);
            i.putExtra(CodeEditorActivity.EXTRA_FILE_PATH, file.getAbsolutePath());
            ctx.startActivity(i);
            return;
        }
        try {
            Uri uri = FileProvider.getUriForFile(ctx, ctx.getPackageName() + ".fileprovider", file);
            String ext = MimeTypeMap.getFileExtensionFromUrl(name);
            String mime = MimeTypeMap.getSingleton().getMimeTypeFromExtension(ext);
            if (mime == null) mime = "*/*";
            Intent view = new Intent(Intent.ACTION_VIEW);
            view.setDataAndType(uri, mime);
            view.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION | Intent.FLAG_ACTIVITY_NEW_TASK);
            ctx.startActivity(Intent.createChooser(view, "Open with"));
        } catch (Exception e) {
            Toast.makeText(ctx, "No app found to open " + file.getName(), Toast.LENGTH_SHORT).show();
        }
    }

    private static boolean isTextCodeFile(String name) {
        return name.endsWith(".py") || name.endsWith(".sh") || name.endsWith(".java")
                || name.endsWith(".xml") || name.endsWith(".json") || name.endsWith(".txt")
                || name.endsWith(".md") || name.endsWith(".js") || name.endsWith(".html")
                || name.endsWith(".css") || name.endsWith(".yml") || name.endsWith(".yaml")
                || name.endsWith(".properties") || name.endsWith(".cfg") || name.endsWith(".conf");
    }
}
