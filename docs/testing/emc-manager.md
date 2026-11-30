# EMC Manager Acceptance Testing

## Usage

- Press **F8** in game, or click **EMC Manager** in the upper-right corner of the pause menu. The key binding can be changed in the controls settings.
- Search by item name or registry ID. The list supports pagination and mouse-wheel page navigation within the list area. Selecting the held item selects only its base item type; it does not change enchantments or other components.
- **Save EMC** saves a positive integer override. **Remove** saves `0` to disable EMC for the base item. **Reset** removes the exact base-item override. Resetting does not guarantee a particular value: tag overrides, recipes, and other mappers still participate in the calculation.
- Click **Apply** after completing a batch of edits. This bypasses the previous pregenerated cache, recalculates EMC, and synchronizes it server-wide without executing player commands or reloading all datapacks. Large modpacks may briefly pause.
- Changes are written to the server's `config/ProjectE/custom_emc.json`, not the connecting player's client configuration. This is shared configuration for the server instance and affects more than the current player.
- The interface does not edit player EMC balances, tags, or individual variants with data components.

## Permissions

The `projecte.command` root permission is always checked first, followed by the relevant node:

| Operation | Permission |
|---|---|
| Save a positive value | `projecte.command.set_emc` |
| Remove EMC (write 0) | `projecte.command.remove_emc` |
| Reset to default (remove the override) | `projecte.command.reset_emc` |
| Apply server-wide changes | All three permissions above |

Without a permissions mod, the original commands' OP level 2 requirement applies. Disabled buttons are only a UI hint; the server still validates every request individually. Applying requires all three permissions because it applies all saved changes, including those made by other administrators or commands.

## Reproducible Development Checks

```powershell
.\gradlew.bat build --console=plain
git diff --check
python scripts/check_emc_manager_translations.py
python scripts/check_emc_manager_render.py
```

The legacy JUnit source set is disabled during the current porting phase; `test NO-SOURCE` is not evidence of passing tests. The translation check validates duplicate JSON keys, matching new keys in both languages, consistency between datagen English strings and shipped resources, and complete translations for UI and network states. The rendering regression script uses the JDK's `javap` to check the background, widget, and text call order in compiled classes; this does not replace in-game visual acceptance testing.

## In-Game Acceptance Matrix (Use a Test World)

1. **Entry points and display**: Check both Chinese and English: F8, the pause-menu button, Tab navigation, searches by name/full ID/namespace, pagination, no results, and the disabled held-item button when empty-handed. Input and selection must survive GUI scale changes. Show a scaling hint when the usable GUI area is smaller than 300×240. In particular, verify that the title, item ID, current EMC, custom value, status text, and page number are visible: vanilla `Screen.render()` draws the background first, so the custom panel must be drawn in `renderBackground()` and text after `super.render()` to prevent the background from covering it again.
2. **Regular players**: An unauthorized account opening the interface should receive a permission error; Save/Remove/Reset/Apply must all be unavailable. Development tests should also send C2S packets directly to verify server-side rejection and confirm that the file remains unchanged.
3. **Granular permissions**: An account with only set permission can save positive values, but cannot bypass remove permission by sending `SET 0` or apply server-wide changes.
4. **Adding and changing values**: Select a test item without EMC and save `123`. Its current value must not change immediately; the interface should show pending changes. After applying, its current value must be `123`. Change it to `456`, apply again, and check tooltips, the Transmutation Table, Condensers, and related recipes.
5. **Removal**: Confirm that removal writes an override of `0` and that the base item has no EMC after applying. Check existing tag/component rules separately; the interface does not remove them.
6. **Reset**: Reset an item with an override and apply. Its value must be recalculated using the original mapping rules; if it originally had no EMC, it should still have none. Disable Reset when no override exists.
7. **Numeric input**: Reject empty input, 0, minus signs, decimals, and values greater than `9223372036854775807`. Allow the maximum long value. Correcting the input to a valid value must clear stale error messages.
8. **Persistence**: Verify the JSON after saving. Closing the interface should warn about unapplied changes; reopening should still show the override. Apply, restart the test server, and confirm that the result persists.
9. **Pregenerated cache**: Enable `usePregenerated` in the test instance and repeat add/change/remove/reset operations. Apply must ignore the old cache and update the cache file. Restarting again must not revert the result.
10. **Multiplayer synchronization**: On a dedicated server, player A edits and applies while player B has a Transmutation Table open; B's table should refresh. B's EMC tooltips and machine behavior must agree. Also test an integrated server opened to LAN with the host, LAN players, and players joining later, especially items carrying dynamic-registry components.
11. **Concurrent conflicts**: A and B query the same item. After A saves a new value, B's attempt to save using stale state must be rejected and display the latest value without overwriting A's change. Responses to old requests must not be accepted after selecting a new item or reopening the window.
12. **Failure paths**: Only in an isolated test instance, make the configuration destination unwritable. Saving must report failure without replacing the original file or in-memory overrides; restore write access and retry. Applying with CustomEMCMapper disabled must report a clear error. An artificially injected mapper exception must not send an empty EMC table; the original table must be restored and retries must remain possible.
13. **Rate limiting**: Rapid consecutive edits should prompt the player to retry later. The server must reject recalculations less than 5 seconds apart. After a timeout, reselect the item to verify its state; do not automatically resend write requests.
14. **Older servers**: When the client has this version but the server lacks the manager packets, hide the pause-menu entry, show an unsupported-server message on F8, and do not send unknown packets.

## Validation Boundaries

Build, resource-check, and static-review results are recorded in the task commit and final response. The in-game steps above are a pending manual acceptance checklist; compilation success alone must not mark them as passed.
