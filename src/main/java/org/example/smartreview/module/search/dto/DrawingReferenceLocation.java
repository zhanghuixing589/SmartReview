package org.example.smartreview.module.search.dto;

public record DrawingReferenceLocation(
        String label,
        Integer pageNo,
        String x,
        String y,
        String width,
        String height,
        String locateText
) {
}
