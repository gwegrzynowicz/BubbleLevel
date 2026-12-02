# Implementation Plan - Professional Bubble Level Application

This plan outlines the steps to transform the current template into a professional Bubble Level application featuring a modern dark UI with gradients and accurate sensor integration.

## Proposed Changes

### [Component Name] UI Theme & Colors
Update the theme to support a deep dark background and define colors for the modern gradients and bubble level elements.

#### [MODIFY] [Color.kt](file:///C:/Users/gwegr/AndroidStudioProjects/BubbleLevel/app/src/main/java/com/example/bubblelevel/ui/theme/Color.kt)
Define specific shades of dark gray, vibrant accent colors (e.g., neon green for level), and gradient colors.

#### [MODIFY] [Theme.kt](file:///C:/Users/gwegr/AndroidStudioProjects/BubbleLevel/app/src/main/java/com/example/bubblelevel/ui/theme/Theme.kt)
Ensure the dark color scheme is used by default and adjust surface/background colors.

### [Component Name] Sensor & Logic
Implement a ViewModel to handle sensor data (Accelerometer and Magnetometer) and expose pitch and roll values.

#### [NEW] [BubbleLevelViewModel.kt](file:///C:/Users/gwegr/AndroidStudioProjects/BubbleLevel/app/src/main/java/com/example/bubblelevel/BubbleLevelViewModel.kt)
- Register sensor listeners.
- Calculate orientation angles using `SensorManager`.
- Expose data via `StateFlow`.

### [Component Name] UI Components
Create the visual representation of the bubble level.

#### [NEW] [BubbleLevelScreen.kt](file:///C:/Users/gwegr/AndroidStudioProjects/BubbleLevel/app/src/main/java/com/example/bubblelevel/ui/BubbleLevelScreen.kt)
- Main screen with a background gradient.
- Display numeric tilt values.
- Contain the `BubbleLevelView`.

#### [NEW] [BubbleLevelView.kt](file:///C:/Users/gwegr/AndroidStudioProjects/BubbleLevel/app/src/main/java/com/example/bubblelevel/ui/components/BubbleLevelView.kt)
- Custom Composable using `Canvas` to draw the level.
- Handle pitch and roll to position the "bubble".

#### [MODIFY] [MainActivity.kt](file:///C:/Users/gwegr/AndroidStudioProjects/BubbleLevel/app/src/main/java/com/example/bubblelevel/MainActivity.kt)
- Set up the `BubbleLevelScreen` as the content.
- Handle lifecycle for sensor registration (via ViewModel).

## Verification Plan

### Automated Tests
- Unit tests for the orientation calculation logic in `BubbleLevelViewModel` (if logic is extracted to a utility class).

### Manual Verification
- Deploy to a physical device.
- Tilt the device and verify the bubble moves accurately.
- Verify the UI matches the "modern dark" and "gradient background" request.
