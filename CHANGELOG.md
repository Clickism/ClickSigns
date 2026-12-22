**New Assets**
- **New: Added "Pointy" Tilesets!**
  - Includes variants: "Street", "Highway", and "Highway (Chevron)"
  - Includes three different heights: "Half", "Single" and "Double"

**New Features**
- **New**: Quick horizontal "Flip" button for signs, plates and symbols that have asymmetric textures.
- Made symbols support separate X and Y scaling, using the "Unlink" button.
- Tilesets now support independent `top`, `bottom`, `left`, and `right` pixel insets (or `uniform`).
- Tilesets can now be set to only tile in one axis (horizontal or vertical) using the new `tileHorizontal` and `tileVertical` properties.
- Sign elements can now be moved using the arrow keys in the editor. Hold *Shift* to move them faster.
- Sign textures can now define an optional `preferredBack` field (either "self" or a texture identifier) to specify which back will be automatically selected when that texture is on the front.
- **New**: Added "Push Element Down" button alongside "Push Element Up" and grouped them together in the editor under "Layer".
- **New**: The texture selector now groups assets hierarchically by *Sign Pack* and *Categories* in a **collapsible tree view**, instead of a flat list. The collapsed state of the tree is saved between sessions.
- You can now press *Shift* while hovering over a texture in the selector to see its **full path** (`namespace:path`) in the tooltip.
- Added support for **unnamed categories**, which are used to group similar textures within a simple category. Moved some default assets into unnamed categories to reduce clutter in the texture selector.
- Added new built in colors: `gray` and `muted_red`.
- **New**: Added a tileset source preview for **Tiler** processors, that visually show the current insets (color-coded for all 4 sides) and how the tileset will be generated. It also now validates the insets and does not allow invalid values to be set.
- Added **overlap-based element layering** so that signs with many elements don't have their elements sticking out of the sign. Z-offset between layers is now calculated based on the distance from the camera, so elements don't cut into each other from afar.
- Sign layout, element layering and other rendering data is now cached for better rendering performance.
- Textures with multiple processors now resize using the last resizable processor (e.g. tiler), and axis transformations (e.g. by rotating) are respected.

**New Pack Format**
- Unified all texture definitions (tileset, static, symbol) into a single `.json` file in their corresponding folder.
- Decoupled actual image assets `.png` from the texture definitions `.json`. Allowing for fully dynamically generated textures, reusing images and variant generation.
- Added using an arbitrary image (instead of the one with the same name) via `"image": "<path>"` in the texture definition.
- Added texture inheritance via `"extends": "<parent>"`. The texture will inherit the base image, processors, colors, etc. from the parent texture. (Whereas `"image"` will just define/override the base image.)
- **Added reusable texture presets (`.preset.json`)** using `"preset": "<path>"`. Presets use the same format as texture definitions, can chain from other presets, and are merged as defaults underneath categories, textures, or variants.
- **Added support for declaring variants for a texture.** Variants can add extra texture processors or change the base texture. Useful for creating different color variants of a texture without having to create a new texture definition for each one.
  - A variant definition derives from its base texture (appending processors, merging colors, inheriting metadata), or starts fresh if it sets its own `"image"` / `"extends"`.
  - Inline variants can be declared in the same `.json` using the `"variants"` field, or shared across textures via a `.preset.json` (and both can be mixed together).
  - Custom variant ID patterns can be set via `"variantId"` (supporting `{base}`, `{dir}`, `{variant}`. Defaults to `"{base}_{variant}"`) (Used internally for keeping generated variant paths same as legacy paths).
- Most default tilesets are now generated using a single texture, and use the `"clicksigns:signs/presets/base_colors.preset.json` to create automatic color variants (that use `replaceColor` processors). It is also recommended to use this preset to create tilesets for your own packs more easily.
- Subcategories can inherit definitions from their parent category using `"inherit": true`. This allows for defining a base category with common definitions, and many (nameless) subcategories that inherit from it without duplicating the definitions.
- **Warning:** Previous texture packs are still supported by a legacy compatibility layer for now, but it is recommended to update your packs to the new format.

**Bug Fixes**
- Fixed: Dedicated server crashes on launch.
- Fixed: 26.1 version not loading in 26.1.2.
- Fixed: Update checker not working for minecraft versions >= 26.1
- Fixed: Buggy dragging of symbol and plate elements.
