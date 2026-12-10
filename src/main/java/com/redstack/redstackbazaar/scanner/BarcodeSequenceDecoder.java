package com.redstack.redstackbazaar.scanner;

import java.util.ArrayList;
import java.util.List;


public class BarcodeSequenceDecoder implements SequenceDecoder {
    @Override
    public List<Integer> decode(String input) {
        if (input == null || !input.matches("[a-z_]*")) {
            throw new IllegalArgumentException(
                    "Only lowercase letters and underscore are allowed");
        }
        List<Integer> boxes = new ArrayList<>();
        int[] index = {0};
        while (index[0] < input.length()) {
            int count = readNumber(input, index);
            int total = 0;
            for (int i = 0; i < count && index[0] < input.length(); i++) {
                total = Math.addExact(total, readNumber(input, index));
            }
            boxes.add(total);
        }
        return boxes;
    }

    private int readNumber(String input, int[] index) {
        int number = 0;
        while (index[0] < input.length()) {
            char c = input.charAt(index[0]++);
            number = Math.addExact(number, c == '_' ? 0 : c - 'a' + 1);
            if (c != 'z') break;
        }
        return number;
    }


}
