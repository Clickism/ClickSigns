**New Features**
- **New: Added "Pointy" Tilesets!**
  - Includes variants: "Street", "Highway", and "Highway (Chevron)"
  - Includes three different heights: "Half", "Single" and "Double"
- **New**: Quick horizontal "Flip" button for signs and symbols that have asymmetric textures.
- Made symbols support separate X and Y scaling, using the "Unlink" button.
- Tilesets now support independent `top`, `bottom`, `left`, and `right` pixel insets (or `uniform`).
- Tilesets can now be set to only tile in one axis (horizontal or vertical) using the new `tileHorizontal` and `tileVertical` properties.
- Sign elements can now be moved using the arrow keys in the editor. Hold *Shift* to move them faster.
- Sign textures can now define an optional `preferredBack` field (either "self" or a texture identifier) to specify which back will be automatically selected when that texture is on the front.
- **New**: Added "Push Element Down" button alongside "Push Element Up" and grouped them together in the editor under "Layer".
- **New**: The texture selector now groups assets hierarchically by *Sign Pack* and *Categories* in a **collapsible tree view**, instead of a flat list. The collapsed state of the tree is saved between sessions.
- You can now press *Shift* while hovering over a texture in the selector to see it's **full path** (`namespace:path`) in the tooltip.
- Added support for **unnamed categories**, which are used to group similar textures within a simple category. Moved some default assets into unnamed categories to reduce clutter in the texture selector.
- Added new built in colors: `gray` and `muted_red`.
- **New**: Added a tileset source preview for **Tiler** processors, that visually show the current insets (color-coded for all 4 sides) and how the tileset will be generated. It also now validates the insets and does not allow invalid values to be set.

**New Pack Format**
- Unified all texture definitions (tilset, static, symbol) into a single `.json` file in their corresponding folder.
- Decoupled actual image assets `.png` from the texture definitions `.json`. Allowing for fully dynamically generated textures, reusing images and variant generation.
- Renamed the `"base"` field to `"image"` for clarity.
- Added texture inheritance via `"extends": "<parent>"`. The texture will inherit the base image, processors, colors, etc. from the parent texture. (Whereas `"image"` will just define/override the base image.)
- **Added support for declaring variants for a texture.** Variants can add extra texture processors or change the base texture. Useful for creating different color variants of a texture without having to create a new texture definition for each one.
  - A variant definition can override any field of the parent texture and append additional texture processors.
  - Inline variants can be declared in the same `.json` using the `"variants"` field.
  - External variants can also be declared in a separate `.variants.json` file in any folder. Textures can then include variants from that file using `"variantsFrom": "<path>"`.
  - External and internal variants can be mixed together.
- Subcategories can inherit definitions from their parent category using `"inherit": true`. This allows for defining a base category with common definitions, and many (nameless) subcategories that inherit from it without duplicating the definitions.
- **Warning:** Previous texture packs are still supported by a legacy compatibilty layer, but it is recommended to update your packs to the new format.

**Bug Fixes**
- Fixed: Dedicated server crashes on launch.
- Fixed: 26.1 version not loading in 26.1.2.
- Fixed: Update checker not working for minecraft versions >= 26.1
- Fixed: Buggy dragging of symbol and plate elements.
