# COMP2042 Snake - Software Maintenance Coursework

**Author:** Zou Hanrui

## GitHub

https://github.com/Zouhanrui2007/Developing-Maintainable-Software-Coursework

## Compilation Instructions

### Prerequisites

- JDK 23 or newer.<br>
  Set `JAVA_HOME` to your JDK installation and add its `bin`
  directory to your `PATH`.
- Apache Maven 3.9+ or the included Maven Wrapper.<br>
  Maven downloads JavaFX
  25.0.1 and the other dependencies on the first build.
- The project was developed with IntelliJ IDEA and JDK 23.

Run the commands from the project root, where `pom.xml` is located.

### Build and run

With Maven installed:

```sh
mvn clean package
java -jar target/snake-javafx.jar
```

**Windows (PowerShell) with the Maven Wrapper**

```powershell
.\mvnw.cmd clean package
java -jar target/snake-javafx.jar
```

**macOS or Linux with the Maven Wrapper**

```sh
sh mvnw clean package
java -jar target/snake-javafx.jar
```

### Run directly or run the tests

Run the first command to launch the game without packaging.<br>
Run the second command to execute the JUnit tests.

**With Maven installed**

```sh
mvn javafx:run
mvn test
```

**Windows (PowerShell) with the Maven Wrapper**

```powershell
.\mvnw.cmd javafx:run
.\mvnw.cmd test
```

**macOS or Linux with the Maven Wrapper**

```sh
sh mvnw javafx:run
sh mvnw test
```

The main class is `com.comp2042.Main`.<br>
Images, audio and stylesheets are
loaded from the classpath.<br>
High scores are saved to
`~/.comp2042-snake/high-scores.properties`.

## Implemented and Working Properly

- The game have 3 difficulty levels, including the easy (snake can cross the border) , normal and difficult (speed of snake increase from 8.5 to 13) .
  <br>The difficulty setting applies to Classic and Levels 1–3. Easy and Normal both move at 8.5 cells per second, and Hard moves at 13.
- Add three extra game levels with different obstacles' arrangement, and they have difficulty levels as well.
- Levels do not have silver coin and have the fixed target (get 8, 12, 16 coins), players do not need to fill the board now.
- The coins have different abilities, including gold coin (15 points), sliver coin (add obstacles), blue coin (warp the border) and rainbow coin (speed +5).
- Add 2 new props in all game mode, hammer (break obstacles in 8 seconds) and heart (an extra life), each time eat the coin, props have 20% chance to appear and will miss in 5 seconds.
  <br>A Heart revives the snake in single-player. In Versus, it prevents one collision penalty and the snake still respawns as usual.
- Press p to stop the game and open pause menu, + to enter fullscreen and - to return back, esc return to the main menu.
  <br>I originally planned to use `+`. In the current version, press `=` without Shift to enter fullscreen. I kept this binding after having trouble with `Shift` + `=`.
  <br>Press `-` to return to windowed mode. `Esc` exits fullscreen first. In windowed mode, `Esc` returns to the main menu.
- Versus supports two players together, press space to start the race and players can choose between WASD and arrow-key controls.
- If only a player, robot can play as p2 to against players, it will search for the closest coin and choose the way with larger space.
  <br>The robot looks for the nearest reachable coin. If two directions take the same number of steps, it chooses the one with more space.
- The music include background, menu, win and lose, coins eaten and tap the keys, fix the coin sound as it do not use.
  <br>The main menu and gameplay use separate music tracks. The game still uses the original coin pickup sound, and the main and pause menus share the same button click sound.
- In game highest score is saved differently in classic and versus mode, as levels do not need this.
  <br>Classic, local Versus and robot Versus each have a separate high score.

## Implemented but Not Working Properly

- In classic game mode, some obstacles lead by silver coin may make it impossible to fill the board. 
- The obstacle generator checks that the space connected and that the snake has a safe way for its next few moves. 
- A full-board route can still be impossible in some situation.

## Features Not Implemented

- **Separate game setup menu** 
- I originally planned to open a separate screen after the player clicked
  Start, where they could choose a game mode and difficulty.<br>
- Kept access to these options in the main menu to make it simpler
  for players to start a game.

- **Area capture mode**
- I considered a separate mode where the player could use the snake's body
  to enclose an area and collect all the coins inside it at once.<br>
- Change to develop two players' versus and a robot player
  because they fit the game I wanted to build better, which is more interesting.

## New Java Classes

All files listed below are in `src/main/java/com/comp2042/`.

- `GameAudio`  manages menu and background music and plays sound effects for coins, results and button clicks.
- `GameWindow`  builds the shared layout for player and versus, keep the game content proportional in fullscreen and handles window shortcuts.
- `Hammer` make the snake can break obstacles in 8 seconds.
- `Heart`  save hearts as extra lives and controls how they are used in each mode.
- `HighestScores` save and load the highest score for classic and versus game mode.
- `Level` defines the obstacle places and coin targets for the level mode.
- `PauseMenuController` include the continue and main menu buttons.
- `PropManager` handles prop spawning, expiry, pickup and stores each player's hammer and hearts.
- `Robot` use breadth-first search (BFS) to find the nearest reachable coin and prefers the way with more open space.
- `VersusController` read keyboard input, the timer and round transitions.
- `VersusMatch` apply the rules for movement, collision, scoring and respawning between players.
- `VersusMenuController` let players select a control method or a robot as enemy.
- `VersusView` draw both snakes with different colors and displays scores, countdown and results.

## Modified Java Classes

All classes listed below are in `src/main/java/com/comp2042/`.

- `Main` keeps `main()` as the launcher, put the JavaFX lifecycle into the nested `SnakeApplication` class. 
The application creates the shared `ViewManager` at startup and releases audio resources on exit.

- `Game` add a fixed coin target for each numbered level and keeps the board-based target for classic. 
It fixes the error when reducing the classic target and restores the original target when restarted.

- `Snake` uses shared direction offsets and a single `nextCell()` method for movement and border wrapping. 
It checks obstacles at the cells and tracks a target length so the Classic snake can grow back when moving.

- `GameController` coordinates the player part. It limits change in directions, 
restores level obstacles before placing the first coin on restart and stop timer when the player end the game. 
It also connects the round to pause, audio, props and classic highest scores.

- `GameView` draw the snake sprites directly on the maps during the rotation and move.  
It displays the score, level progress and power-up status above the board.
  <br>Drawing the original sprites directly on the canvas removes the repeated image snapshots that slowed the game down when the snake grew.

- `Coin` collected coin creation all in `spawnAt()` and selects positions from free spaces. 
It prefers open areas and straight passages and gives coins a shared default value.

- `BlueCoin` moves the border-wrapping effect into `onCollected()` ,
reports it through `allowsBorderWrapping()` so both game modes can use the same rule for wrap the border.

- `GoldCoin` keep the score equal to 15 points in a constant and accepts the position from the shared coin generator.

- `RainbowCoin` provides speed +5 through `getSpeedBonus()`.
  The shared generator in `Coin` uses a separate random outcome for Rainbow coins,
  fixing the branch that prevented them from spawning by change the number.

- `SilverCoin` puts obstacles into map when collected in classic and versus mode,
reduces the win target by the number of obstacles placed as it can not collect the coins in obstacles. 
This keeps the target when the placement checks reject by some candidates.
  <br>The win target changes only in Classic and only counts the walls that were actually placed. In Versus, the round ends when the timer runs out.

- `Obstacle` rejects unacceptable and overlapping walls, uses breadth-first search 
to keep at least open space connected and rejects walls that may create dead ends. 
In classic, it also checks snake movement and the balance of checkerboard colors where applicable.

- `MainMenuController` keeps level and difficulty select in main menu and opens the versus menu, 
starts the selected game mode. Closing the game window returns the player to the main menu.

- `ViewManager` uses the primary window loads menu resources from the classpath, 
and supplies the shared player and highest score store to the game controllers.

## Unexpected Problems

- **Silver Coin obstacle placement**
- Eating a Silver Coin adds random obstacles, but some obstacles make it difficult for the snake
  to reach a coin or fill the board in Classic mode.

- I first checked for obstacles diagonally adjacent to each candidate wall and kept the outer edge of the board clear. 
This was intended to prevent dead ends, but walls could still block routes elsewhere on the board.

-  Then I checked that every space place have at least two open neighbor space, so the snake would have a way in and a way out. 
This still allowed an enclosed 4×4 area. Cells inside the area could satisfy the rule even though the snake could not enter from the rest of the board.

- In the current version, I use breadth-first search to check that all open cells stay connected and reject walls that create new dead ends.
In Classic mode, the game also simulates up to six moves to check that the snake has a safe route and checks the balance of the two checkerboard colors. 
Some layouts can still pass these checks without leaving a route that fills the entire board.

## Testing

The 11 JUnit tests passed with JDK 23. Run them with `mvn test`. They cover
scoring, win targets, restarting, silver-coin obstacle placement,
direction changes and blue-coin wrapping.

## Asset Credits

- [Music and sound effects](src/main/resources/resources/audio/CREDITS.txt)
- [Hammer and Heart sprites](src/main/resources/resources/props/CREDITS.txt)
