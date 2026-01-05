package com.gimvisualiser.models;

public class ItemStack
{
    private int id;
    private int quantity;
    private int slot;

    public ItemStack() {}

    public ItemStack(int id, int quantity, int slot)
    {
        this.id = id;
        this.quantity = quantity;
        this.slot = slot;
    }

    public int getId() { return id; }
    public void setId(int id) { this.id = id; }

    public int getQuantity() { return quantity; }
    public void setQuantity(int quantity) { this.quantity = quantity; }

    public int getSlot() { return slot; }
    public void setSlot(int slot) { this.slot = slot; }
}
