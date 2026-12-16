package com.smartpark.dto;

/**
 * Request DTO for creating or updating a parking section.
 */
public final class SectionRequestDto {

    private final String name;
    private final String layoutInfoJson;
    private final int displayOrder;

    public SectionRequestDto(String name, String layoutInfoJson, int displayOrder) {
        this.name = name;
        this.layoutInfoJson = layoutInfoJson;
        this.displayOrder = displayOrder;
    }

    public String getName() { return name; }
    public String getLayoutInfoJson() { return layoutInfoJson; }
    public int getDisplayOrder() { return displayOrder; }
}
