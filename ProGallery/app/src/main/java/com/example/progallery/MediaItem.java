package com.example.progallery;

import android.net.Uri;

public class MediaItem {
    public final Uri uri;
    public final String name;
    public final boolean video;

    public MediaItem(Uri uri, String name, boolean video) {
        this.uri = uri;
        this.name = name;
        this.video = video;
    }
}
