import QtQuick

// The wallpaper with its lights out. The orange pixel comes on, the P follows, and once Plasma is nearly up the light
// reaches the wall. Plasma closes the splash without a fade, so its last picture is the wallpaper itself.
Rectangle {
    id: root
    color: "#0a0f15"

    // Set by ksplashqml: 2 when it starts, 5 when the session is up, and it exits at 6.
    property int stage
    property bool intro: true
    readonly property bool finishing: stage >= 5
    onFinishingChanged: if (finishing) reveal.start()

    // Where tools/pixelmachine/wallpaper.py puts the P, and Plasma's scaled and cropped wallpaper.
    readonly property real zoom: Math.max(width / 1920, height / 1080)
    // In the order a pen writes the letter.
    readonly property var strokes: [[0, 5], [0, 4], [0, 3], [0, 2], [0, 1], [0, 0], [1, 0], [2, 0], [3, 0], [4, 1], [4, 2], [3, 3], [2, 3], [1, 3]]

    component Wall: Image {
        required property real unit
        anchors.fill: parent
        fillMode: Image.PreserveAspectCrop
        sourceSize: Qt.size(Math.round(1920 * unit), Math.round(1080 * unit))
    }

    component Pixel: Rectangle {
        required property real unit
        property int column
        property int row
        x: (column * 48 + 3) * unit
        y: (row * 48 + 3) * unit
        width: 42 * unit
        height: width
        radius: 5 * unit
    }

    Wall {
        unit: root.zoom
        source: "wall.svg"
    }

    Item {
        x: (root.width - 1920 * root.zoom) / 2 + 18 * 48 * root.zoom
        y: (root.height - 1080 * root.zoom) / 2 + (8 * 48 - 12) * root.zoom

        Repeater {
            model: root.strokes
            Pixel {
                id: tile
                unit: root.zoom
                required property var modelData
                required property int index
                column: modelData[0]
                row: modelData[1]
                color: "#f4f1ea"
                opacity: 0

                SequentialAnimation {
                    running: true
                    PauseAnimation { duration: 450 + tile.index * 70 }
                    NumberAnimation { target: tile; property: "opacity"; to: 1; duration: 160 }
                }
                // While Plasma loads, a dimmer pixel runs along the letter.
                SequentialAnimation {
                    running: !root.intro && !root.finishing
                    loops: Animation.Infinite
                    PauseAnimation { duration: tile.index * 70 }
                    NumberAnimation { target: tile; property: "opacity"; to: 0.35; duration: 140 }
                    NumberAnimation { target: tile; property: "opacity"; to: 1; duration: 320 }
                    PauseAnimation { duration: 1400 - tile.index * 70 }
                }
            }
        }

        Pixel {
            id: lamp
            unit: root.zoom
            column: 2
            row: 2
            color: "#ff6b4a"
            opacity: 0

            SequentialAnimation {
                running: true
                NumberAnimation { target: lamp; property: "opacity"; to: 1; duration: 350; easing.type: Easing.OutQuad }
                PauseAnimation { duration: 1400 }
                PropertyAction { target: root; property: "intro"; value: false }
            }
            SequentialAnimation {
                running: !root.intro && !root.finishing
                loops: Animation.Infinite
                NumberAnimation { target: lamp; property: "opacity"; to: 0.55; duration: 930; easing.type: Easing.InOutSine }
                NumberAnimation { target: lamp; property: "opacity"; to: 1; duration: 930; easing.type: Easing.InOutSine }
            }
        }
    }

    Wall {
        id: lit
        unit: root.zoom
        asynchronous: true
        source: "../../../../../wallpapers/PixelMachine/contents/images/1920x1080.svg"
        opacity: 0
        NumberAnimation { id: reveal; target: lit; property: "opacity"; to: 1; duration: 400; easing.type: Easing.OutQuad }
    }
}
