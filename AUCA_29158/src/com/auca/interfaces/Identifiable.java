package com.auca.interfaces;

/** Every record in TAMS can be identified, named and checked for being active. */
public interface Identifiable {
    String getId();

    String getDisplayName();

    boolean isActive();
}
