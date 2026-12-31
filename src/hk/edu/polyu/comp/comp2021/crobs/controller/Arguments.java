package hk.edu.polyu.comp.comp2021.crobs.controller;

import hk.edu.polyu.comp.comp2021.crobs.model.CrobsException;

import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.Arrays;

/**
 * The words that follow a command name, read one at a time from left to right and converted to
 * the type the command needs. A malformed word becomes a {@link CrobsException} with a clear message.
 */
final class Arguments {
    private static final DateTimeFormatter TIME_FORMAT = DateTimeFormatter.ofPattern("HH:mm");

    private final String[] words;
    private int position;

    /**
     * Wraps the words of one command.
     *
     * @param words the arguments, without the command name
     */
    Arguments(String[] words) {
        this.words = Arrays.copyOf(words, words.length);
    }

    /**
     * Returns the number of words that have not been read yet.
     *
     * @return the remaining word count
     */
    int remaining() {
        return words.length - position;
    }

    /**
     * Reads the next word as plain text.
     *
     * @return the word
     */
    String word() {
        String word = words[position];
        position++;
        return word;
    }

    /**
     * Reads the next word if there is one.
     *
     * @return the word, or an empty string when all words have been read
     */
    String optionalWord() {
        return remaining() > 0 ? word() : "";
    }

    /**
     * Reads all remaining words as one text separated by single spaces (a name or purpose).
     *
     * @return the remaining words joined together
     */
    String rest() {
        String text = String.join(" ", Arrays.copyOfRange(words, position, words.length));
        position = words.length;
        return text;
    }

    /**
     * Reads the next word as a whole number.
     *
     * @param what the name of the value, used in the error message
     * @return the number
     * @throws CrobsException if the word is not a whole number
     */
    int number(String what) throws CrobsException {
        String text = word();
        try {
            return Integer.parseInt(text);
        } catch (NumberFormatException e) {
            throw new CrobsException("Invalid " + what + " '" + text + "'. Please enter a whole number.");
        }
    }

    /**
     * Reads the next word as a date.
     *
     * @return the date
     * @throws CrobsException if the word is not a valid yyyy-MM-dd date
     */
    LocalDate date() throws CrobsException {
        String text = word();
        try {
            return LocalDate.parse(text);
        } catch (DateTimeParseException e) {
            throw new CrobsException("Invalid date '" + text + "'. Use yyyy-MM-dd, e.g. 2026-12-01.");
        }
    }

    /**
     * Reads the next word as a time of day.
     *
     * @return the time
     * @throws CrobsException if the word is not a valid HH:mm time
     */
    LocalTime time() throws CrobsException {
        String text = word();
        try {
            return LocalTime.parse(text, TIME_FORMAT);
        } catch (DateTimeParseException e) {
            throw new CrobsException("Invalid time '" + text + "'. Use HH:mm, e.g. 09:30.");
        }
    }
}
