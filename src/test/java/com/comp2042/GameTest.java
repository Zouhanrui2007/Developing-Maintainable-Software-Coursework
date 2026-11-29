package com.comp2042;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class GameTest {
    @Test
    void pointsAccumulateAcrossCoins() {
        Game game = new Game(3, 3, true, 'N');  //check points of coins

        game.addPoints(5);
        assertEquals(5, game.getScorePoints());

        game.addPoints(15);
        assertEquals(20, game.getScorePoints());
    }

    @Test
    void emptyBoardIsWonAfterEighteenCoins() {  //check how to win
        Game game = new Game(3, 3, true, 'N');

        assertFirstWinAfter(game, 7);
    }

    @Test
    void boardWithThreeObstaclesIsWonAfterFifteenCoins() {      //how to win with obstacle
        Game game = new Game(4, 4, true, 'N');
        game.decMaxScore(4);

        assertFirstWinAfter(game, 10);
    }

    @Test
    void restartingClearsPointsAndRestoresTheOriginalWinTarget() {      //check data reset
        Game game = new Game(4, 4, true, 'N');
        game.decMaxScore(4);
        game.addPoints(10);
        game.incScore();

        game.resetScore();

        assertEquals(0, game.getScorePoints());
        assertFirstWinAfter(game, 14);
    }

    private static void assertFirstWinAfter(Game game, int expectedCoins) {
        for (int collected = 0; collected < expectedCoins; collected++) {   //check number of coins
            assertFalse(game.gameWon(), "end after " + collected + " coins");
            game.incScore();
        }
        assertTrue(game.gameWon(), "won after " + expectedCoins + " coins");
    }
}
