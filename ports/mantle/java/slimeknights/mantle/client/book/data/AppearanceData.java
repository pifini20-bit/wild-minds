package slimeknights.mantle.client.book.data;

import net.minecraft.resources.Identifier;
import slimeknights.mantle.client.screen.book.Textures;
import javax.annotation.Nullable;
import java.util.Objects;

/**
 * This class represents the JSON structure of book appearance
 */
@SuppressWarnings("unused")
public class AppearanceData implements IDataItem {
  // cover
  @Nullable
  private Identifier coverTexture;
  /**
   * Title on the cover of the book
   */
  public String title = "";
  /**
   * Smaller subtitle, typically author information
   */
  public String subtitle = "";
  /**
   * Title used on export, not rendered. If empty, defaults to {@link #title}
   */
  public String exportTitle = "";
  /**
   * Color to tint the cover background
   */
  public int coverColor = 9127473;
  /**
   * Color of the cover text
   */
  private int coverTextColor = 11436032;
  // general book
  @Nullable
  private Identifier bookTexture;
  /**
   * Color to tint navigation arrows
   */
  public int arrowColor = 16777171;
  /**
   * Color to tint hovered navigation arrows
   */
  public int arrowColorHover = 16733212;
  /**
   * Color used when hovering over a selectable element
   */
  public int hoverColor = 2012107804;
  private int pageTint = 16777215;
  /**
   * If true, page numbers are drawn below each page
   */
  public boolean drawPageNumbers = true;
  /**
   * If true, draws the text below elements in selection lists such as indexes
   */
  public boolean drawSectionListText = false;
  /**
   * If true, draws the index with 4 columns. False draws with 3
   */
  public boolean drawFourColumnIndex = false;
  /**
   * If true, titles on pages will be centered
   */
  public boolean centerPageTitles = false;
  /**
   * If true, page titles will be rendered slightly larger
   */
  public boolean largePageTitles = false;
  /**
   * If true, use {@link net.minecraft.client.Minecraft#UNIFORM_FONT} for the book font. Notably a bit smaller and often more readable.
   */
  public boolean uniformFont = false;
  // specific sections
  /**
   * Color of slots in various recipes
   */
  public int slotColor = 16745548;
  /**
   * Color to tint locked content
   */
  public int lockedSectionColor = 0;
  /**
   * Color of the button for structure UIs
   */
  public int structureButtonColor = 14934972;
  /**
   * Color of the button for structure UIs when hovered
   */
  public int structureButtonColorHovered = 7786984;
  /**
   * Color of the button for structure UIs when animation is toggled
   */
  public int structureButtonColorToggled = 6801256;
  /**
   * Currently unused, purpose uncertain
   */
  public float scale = 0.5F;

  /**
   * Gets the book cover texture
   */
  public Identifier getCoverTexture() {
    return Objects.requireNonNullElse(coverTexture, Textures.TEX_BOOKFRONT);
  }

  /**
   * Gets texture for book pages and elements
   */
  public Identifier getBookTexture() {
    return Objects.requireNonNullElse(bookTexture, Textures.TEX_BOOK);
  }

  @Override
  public void load() {
  }

  /**
   * Color of the cover text
   */
  public void setCoverTextColor(final int coverTextColor) {
    this.coverTextColor = coverTextColor;
  }

  /**
   * Color of the cover text
   */
  public int getCoverTextColor() {
    return this.coverTextColor;
  }

  public void setPageTint(final int pageTint) {
    this.pageTint = pageTint;
  }

  public int getPageTint() {
    return this.pageTint;
  }
}
