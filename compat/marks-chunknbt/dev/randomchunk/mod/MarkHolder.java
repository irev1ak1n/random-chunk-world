package dev.randomchunk.mod;

/** Implemented by every chunk through a mixin; holds the fingerprint of the rules that randomized it. */
public interface MarkHolder {
    String randomchunk$getMark();

    void randomchunk$setMark(String mark);
}
