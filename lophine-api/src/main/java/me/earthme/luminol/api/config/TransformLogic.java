package me.earthme.luminol.api.config;

import org.jetbrains.annotations.NotNull;

public interface TransformLogic {
    @NotNull Object transform(@NotNull Object obj);
}