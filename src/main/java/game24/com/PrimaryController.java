package game24.com;

import javafx.fxml.FXML;
import javafx.scene.control.Alert;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;

import java.io.InputStream;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Random;

public class PrimaryController {

    // --- FXML bindings ---
    @FXML private ImageView card1Image, card2Image, card3Image, card4Image;
    @FXML private Label card1Value, card2Value, card3Value, card4Value;
    @FXML private TextField expressionField;

    // Display names (A, J, Q, K) used for validation messages
    private static final String[] CARD_NAMES     = {"A", "2", "3", "4", "5", "6", "7", "8", "9", "10", "J",  "Q",  "K"};
    // Filename rank segment matching the PNG naming convention
    private static final String[] CARD_FILENAMES = {"ace","2","3","4","5","6","7","8","9","10","jack","queen","king"};
    private static final int[]    CARD_VALUES    = { 1,   2,   3,   4,   5,   6,   7,   8,   9,  10,   11,   12,   13};
    private static final String[] SUITS          = {"clubs", "diamonds", "hearts", "spades"};

    private final int[]    cardValues = new int[4];
    private final String[] cardNames  = new String[4];

    // -----------------------------------------------------------------------
    //  Lifecycle
    // -----------------------------------------------------------------------

    @FXML
    public void initialize() {
        refreshCards();
    }

    // -----------------------------------------------------------------------
    //  Refresh – pick four random cards
    // -----------------------------------------------------------------------

    @FXML
    private void refreshCards() {
        Random rand = new Random();
        ImageView[] imageViews = {card1Image, card2Image, card3Image, card4Image};
        Label[]     valueLabels = {card1Value, card2Value, card3Value, card4Value};

        for (int i = 0; i < 4; i++) {
            int rankIdx = rand.nextInt(CARD_NAMES.length);
            String suit = SUITS[rand.nextInt(SUITS.length)];

            cardValues[i] = CARD_VALUES[rankIdx];
            cardNames[i]  = CARD_NAMES[rankIdx];

            // Load card image from /png/{rank}_of_{suit}.png
            String path = "/png/" + CARD_FILENAMES[rankIdx] + "_of_" + suit + ".png";
            InputStream is = PrimaryController.class.getResourceAsStream(path);
            if (is != null) {
                imageViews[i].setImage(new Image(is));
            }

            // Show numeric value hint below the image for face cards / Ace
            boolean isFace = cardValues[i] == 1 || cardValues[i] >= 11;
            valueLabels[i].setText(isFace ? "(= " + cardValues[i] + ")" : "");
        }

        if (expressionField != null) {
            expressionField.clear();
        }
    }

    // -----------------------------------------------------------------------
    //  Verify – validate and evaluate the player's expression
    // -----------------------------------------------------------------------

    @FXML
    private void verifyExpression() {
        String expr = expressionField.getText().trim();

        if (expr.isEmpty()) {
            showAlert("Error", "Please enter an expression.");
            return;
        }

        // 1. Extract all integer literals from the expression
        List<Integer> used = extractNumbers(expr);
        if (used == null) {
            showAlert("Error", "Invalid expression.\nOnly digits, +, -, *, /, and parentheses ( ) are allowed.");
            return;
        }
        if (used.size() != 4) {
            showAlert("Error", "You must use exactly 4 numbers — one for each card.\nYou used " + used.size() + " number(s).");
            return;
        }

        // 2. Check that the numbers used match the four card values (as a multiset)
        int[] sortedCards = Arrays.copyOf(cardValues, 4);
        Arrays.sort(sortedCards);
        int[] sortedUsed = used.stream().mapToInt(Integer::intValue).toArray();
        Arrays.sort(sortedUsed);

        if (!Arrays.equals(sortedCards, sortedUsed)) {
            String cardStr = cardNames[0] + " (" + cardValues[0] + "), "
                           + cardNames[1] + " (" + cardValues[1] + "), "
                           + cardNames[2] + " (" + cardValues[2] + "), "
                           + cardNames[3] + " (" + cardValues[3] + ")";
            showAlert("Incorrect", "The numbers in your expression do not match the four cards!\nCards: " + cardStr);
            return;
        }

        // 3. Evaluate and check the result
        try {
            double result = evaluate(expr);
            if (Math.abs(result - 24.0) < 1e-9) {
                showAlert("Correct!", "Congratulations! Your expression evaluates to 24!");
            } else {
                // Format result cleanly (no ".0" for whole numbers)
                String resultStr = (result == Math.floor(result))
                        ? String.valueOf((long) result)
                        : String.format("%.4f", result);
                showAlert("Incorrect", "Your expression evaluates to " + resultStr + ", not 24.");
            }
        } catch (ArithmeticException e) {
            showAlert("Error", "Division by zero is not allowed.");
        } catch (Exception e) {
            showAlert("Error", "Could not evaluate expression: " + e.getMessage());
        }
    }

    // -----------------------------------------------------------------------
    //  Helper – extract all integer literals; returns null on illegal chars
    // -----------------------------------------------------------------------

    private List<Integer> extractNumbers(String expr) {
        List<Integer> numbers = new ArrayList<>();
        StringBuilder current = new StringBuilder();

        for (char c : expr.toCharArray()) {
            if (Character.isDigit(c)) {
                current.append(c);
            } else {
                if (current.length() > 0) {
                    numbers.add(Integer.parseInt(current.toString()));
                    current.setLength(0);
                }
                if (c != '+' && c != '-' && c != '*' && c != '/' && c != '(' && c != ')' && c != ' ') {
                    return null; // illegal character
                }
            }
        }
        if (current.length() > 0) {
            numbers.add(Integer.parseInt(current.toString()));
        }
        return numbers;
    }

    // -----------------------------------------------------------------------
    //  Helper – evaluate an arithmetic expression string
    // -----------------------------------------------------------------------

    private double evaluate(String expr) {
        return new Parser(expr.replaceAll("\\s+", "")).parseExpression();
    }

    // -----------------------------------------------------------------------
    //  Helper – show an information dialog
    // -----------------------------------------------------------------------

    private void showAlert(String title, String message) {
        Alert alert = new Alert(Alert.AlertType.INFORMATION);
        alert.setTitle(title);
        alert.setHeaderText(null);
        alert.setContentText(message);
        alert.showAndWait();
    }

    // -----------------------------------------------------------------------
    //  Recursive-descent expression parser
    //  Grammar:
    //    expression  = term  ( ('+' | '-') term  )*
    //    term        = factor ( ('*' | '/') factor )*
    //    factor      = '(' expression ')' | '-' factor | number
    //    number      = [0-9]+
    // -----------------------------------------------------------------------

    private static class Parser {
        private final String input;
        private int pos = 0;

        Parser(String input) {
            this.input = input;
        }

        double parseExpression() {
            double result = parseTerm();
            while (pos < input.length() && (peek() == '+' || peek() == '-')) {
                char op = input.charAt(pos++);
                double right = parseTerm();
                result = (op == '+') ? result + right : result - right;
            }
            return result;
        }

        private double parseTerm() {
            double result = parseFactor();
            while (pos < input.length() && (peek() == '*' || peek() == '/')) {
                char op = input.charAt(pos++);
                double right = parseFactor();
                if (op == '/' && right == 0.0) {
                    throw new ArithmeticException("Division by zero");
                }
                result = (op == '*') ? result * right : result / right;
            }
            return result;
        }

        private double parseFactor() {
            if (pos < input.length() && peek() == '(') {
                pos++; // consume '('
                double result = parseExpression();
                if (pos >= input.length() || input.charAt(pos) != ')') {
                    throw new IllegalArgumentException("Missing closing parenthesis");
                }
                pos++; // consume ')'
                return result;
            }
            if (pos < input.length() && peek() == '-') {
                pos++;
                return -parseFactor();
            }
            return parseNumber();
        }

        private double parseNumber() {
            int start = pos;
            while (pos < input.length() && Character.isDigit(input.charAt(pos))) {
                pos++;
            }
            if (start == pos) {
                throw new IllegalArgumentException("Expected a number at position " + pos);
            }
            return Double.parseDouble(input.substring(start, pos));
        }

        private char peek() {
            return input.charAt(pos);
        }
    }
}
