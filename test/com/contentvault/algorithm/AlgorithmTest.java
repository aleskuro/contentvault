package com.contentvault.algorithm;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Random;

import org.junit.Test;

public class AlgorithmTest {

    private record Card(int rank, int order) {
    }

    @Test
    public void mergeSortGivesTheSameResultAsTheJavaLibrary() {
        Random random = new Random(42);
        for (int size : new int[] {0, 1, 2, 3, 10, 101, 5000}) {
            List<Integer> numbers = new ArrayList<>();
            for (int i = 0; i < size; i++) {
                numbers.add(random.nextInt(1000));
            }
            List<Integer> expected = new ArrayList<>(numbers);
            Collections.sort(expected);
            assertEquals(expected, MergeSort.sort(numbers, Comparator.naturalOrder()));
        }
    }

    @Test
    public void mergeSortKeepsEqualItemsInOrderAndLeavesTheOriginalAlone() {
        Random random = new Random(7);
        List<Card> cards = new ArrayList<>();
        for (int i = 0; i < 500; i++) {
            cards.add(new Card(random.nextInt(5), i));
        }
        List<Card> original = new ArrayList<>(cards);
        List<Card> sorted = MergeSort.sort(cards, Comparator.comparingInt(Card::rank));
        for (int i = 1; i < sorted.size(); i++) {
            Card previous = sorted.get(i - 1);
            Card current = sorted.get(i);
            assertTrue(previous.rank() < current.rank() || previous.rank() == current.rank() && previous.order() < current.order());
        }
        assertEquals(original, cards);
    }

    @Test
    public void mergeSortCanSortDownwards() {
        assertEquals(List.of(3, 2, 1), MergeSort.sort(List.of(2, 3, 1), Comparator.reverseOrder()));
    }

    @Test
    public void binarySearchFindsEveryItemInASortedList() {
        List<Integer> numbers = new ArrayList<>();
        for (int i = 0; i < 1000; i++) {
            numbers.add(i * 2);
        }
        for (int wanted = -1; wanted <= 2000; wanted++) {
            int target = wanted;
            int index = BinarySearch.indexOf(numbers, value -> Integer.compare(value, target));
            assertEquals(wanted >= 0 && wanted % 2 == 0 && wanted < 2000 ? wanted / 2 : -1, index);
        }
    }

    @Test
    public void binarySearchFindsAllEqualItems() {
        List<Integer> numbers = List.of(1, 2, 2, 2, 5, 9, 9);
        assertEquals(List.of(2, 2, 2), BinarySearch.findAll(numbers, value -> Integer.compare(value, 2)));
        assertEquals(List.of(9, 9), BinarySearch.findAll(numbers, value -> Integer.compare(value, 9)));
        assertEquals(List.of(1), BinarySearch.findAll(numbers, value -> Integer.compare(value, 1)));
        assertTrue(BinarySearch.findAll(numbers, value -> Integer.compare(value, 3)).isEmpty());
        assertTrue(BinarySearch.findAll(List.<Integer>of(), value -> value).isEmpty());
    }

    @Test
    public void linearSearchKeepsTheOrder() {
        assertEquals(List.of("beta", "abba"), LinearSearch.findAll(List.of("beta", "gam", "abba"), word -> word.contains("b")));
    }

    @Test
    public void similarTitlesAreRecognised() {
        assertEquals(1, TitleSimilarity.score("5 Hooks that work!", "5 hooks that WORK"), 0);
        assertTrue(TitleSimilarity.score("How to write better hooks", "Writing better hooks") >= TitleSimilarity.LIKELY_DUPLICATE);
        assertTrue(TitleSimilarity.score("Morning routine for creators", "Morning routines for creators") >= TitleSimilarity.LIKELY_DUPLICATE);
        assertTrue(TitleSimilarity.score("Morning routine for creators", "Best cameras under 500") < TitleSimilarity.LIKELY_DUPLICATE);
        assertEquals(0, TitleSimilarity.score("", "Anything"), 0);
    }

    @Test
    public void duplicatesAreGrouped() {
        List<List<Integer>> groups = TitleSimilarity.findGroups(List.of("Desk setup tour", "Budget travel tips", "My desk setup tour",
                "Desk setup tour 2027", "Interview with a chef"));
        assertEquals(1, groups.size());
        assertEquals(List.of(0, 2, 3), groups.get(0));
    }

    @Test
    public void duplicateSearchStaysFastWithManyTitles() {
        List<String> titles = new ArrayList<>();
        for (int i = 0; i < 2000; i++) {
            titles.add("Unique" + i + " subject" + (i * 31) + " topic" + (i % 200));
        }
        long start = System.nanoTime();
        assertFalse(TitleSimilarity.findGroups(titles) == null);
        assertTrue("Took too long", System.nanoTime() - start < 5_000_000_000L);
    }
}
