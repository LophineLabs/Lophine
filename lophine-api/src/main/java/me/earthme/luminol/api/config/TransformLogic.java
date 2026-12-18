package me.earthme.luminol.api.config;

import org.jspecify.annotations.NullMarked;

@NullMarked
public interface TransformLogic {
    Object transform(Object obj);
}