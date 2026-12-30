package com.latmod.yabba.client;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.util.Mth;

/**
 * Scrollbar for screens that show a fixed number of rows.
 */
class RowScroller
{
	static final int WIDTH = 6;

	private final int visibleRows;
	private final int height;
	private int x, y;
	private int firstRow = 0;
	private int maxRow = 0;
	private boolean dragging = false;

	RowScroller(int visibleRows, int rowHeight)
	{
		this.visibleRows = visibleRows;
		height = visibleRows * rowHeight;
	}

	void setPosition(int x, int y)
	{
		this.x = x;
		this.y = y;
	}

	void setRows(int rows)
	{
		maxRow = Math.max(0, rows - visibleRows);
		scrollTo(firstRow);
	}

	void scrollTo(int row)
	{
		firstRow = Mth.clamp(row, 0, maxRow);
	}

	int getFirstRow()
	{
		return firstRow;
	}

	void render(GuiGraphics graphics)
	{
		if (maxRow > 0)
		{
			int barHeight = Math.max(12, height * visibleRows / (visibleRows + maxRow));
			int barY = y + (height - barHeight) * firstRow / maxRow;
			graphics.fill(x, y, x + WIDTH, y + height, 0xFF202020);
			graphics.fill(x, barY, x + WIDTH, barY + barHeight, 0xFFA0A0A0);
		}
	}

	boolean mouseClicked(double mouseX, double mouseY, int button)
	{
		if (button == 0 && mouseX >= x && mouseX < x + WIDTH && mouseY >= y && mouseY < y + height)
		{
			dragging = true;
			return mouseDragged(mouseY);
		}

		return false;
	}

	boolean mouseDragged(double mouseY)
	{
		if (dragging)
		{
			scrollTo((int) Math.round((mouseY - y) / height * maxRow));
		}

		return dragging;
	}

	/**
	 * @return true if the scrollbar was dragged until now
	 */
	boolean mouseReleased()
	{
		boolean wasDragging = dragging;
		dragging = false;
		return wasDragging;
	}

	void mouseScrolled(double amount)
	{
		scrollTo(firstRow - (int) Math.signum(amount));
	}
}
