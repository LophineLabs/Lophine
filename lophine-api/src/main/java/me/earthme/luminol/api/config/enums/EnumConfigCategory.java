package me.earthme.luminol.api.config.enums;

import org.jspecify.annotations.NullMarked;
import org.jspecify.annotations.Nullable;

@NullMarked
public enum EnumConfigCategory {
    OPTIMIZATIONS("optimizations"),   // optimize performance feature
    FIXES("fixes"),                   // fix not vanilla or other bugs caused by folia/paper
    MISC("misc"),                     // unknown classify features
    FUNCTION("function"),             // new functions
    EXPERIMENT("experiment"),         // experimental features
    UNSUPPORTED("unsupported"),       // features we do not want anyone to use
    REMOVED("removed"),               // removed config
    ROOT(null);

    private final @Nullable String baseKeyName;

    EnumConfigCategory(@Nullable String baseKeyName) {
        this.baseKeyName = baseKeyName;
    }

    public @Nullable String getBaseKeyName() {
        return this.baseKeyName;
    }
}