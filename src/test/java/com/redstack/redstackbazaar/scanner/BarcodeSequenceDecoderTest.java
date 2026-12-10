package com.redstack.redstackbazaar.scanner;

import org.junit.jupiter.api.Test;
import java.util.List;
import static org.junit.jupiter.api.Assertions.*;

class BarcodeSequenceDecoderTest {
    private final SequenceDecoder decoder = new BarcodeSequenceDecoder();
    @Test void example1() { assertEquals(List.of(1), decoder.decode("aa")); }
    @Test void example2() { assertEquals(List.of(2,6), decoder.decode("abbcc")); }
    @Test void example3() {
        assertEquals(List.of(28,53,1), decoder.decode("dz_a_aazzaaa"));
    }
    @Test void example4() { assertEquals(List.of(0), decoder.decode("a_")); }
    @Test void example5() {
        assertEquals(List.of(2,7,7), decoder.decode("abcdabcdab"));
    }
    @Test void example6() {
        assertEquals(List.of(2,7,7,0), decoder.decode("abcdabcdab_"));
    }
    @Test void example7() {
        assertEquals(List.of(34), decoder.decode("zdaaaaaaaabaaaaaaaabaaaaaaaabbaa"));
    }
    @Test void example8() {
        assertEquals(List.of(40,1), decoder.decode("za_a_a_a_a_a_a_a_a_a_a_a_a_azaaa"));
    }
    @Test void empty() { assertEquals(List.of(), decoder.decode("")); }
    @Test void partialBox() { assertEquals(List.of(1), decoder.decode("ca")); }
    @Test void trailingZ() { assertEquals(List.of(26), decoder.decode("az")); }
    @Test void invalid() {
        for (String input : List.of("A", "1", "a!", "a ")) {
            assertThrows(IllegalArgumentException.class, () -> decoder.decode(input));
        }
    }
}

