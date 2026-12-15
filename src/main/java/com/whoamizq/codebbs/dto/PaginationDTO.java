package com.whoamizq.codebbs.dto;

import lombok.Data;

import java.util.ArrayList;
import java.util.List;

@Data
public class PaginationDTO<T> {
    private List<T> data = new ArrayList<>();
    private boolean showPrevious;
    private boolean showFirstPage;
    private boolean showNext;
    private boolean showEndPage;
    private Integer page;
    private List<Integer> pages = new ArrayList<>();
    private Integer totalPage;

    public void setPagination(Integer totalPage, Integer page) {
        this.totalPage = totalPage == null ? 0 : totalPage;
        this.pages = new ArrayList<>();

        if (this.totalPage <= 0) {
            this.page = 1;
            this.showPrevious = false;
            this.showNext = false;
            this.showFirstPage = false;
            this.showEndPage = false;
            return;
        }

        int currentPage = page == null ? 1 : Math.max(1, Math.min(page, this.totalPage));
        this.page = currentPage;

        pages.add(currentPage);
        for (int i = 1; i <= 3; i++) {
            if (currentPage - i > 0) {
                pages.add(0, currentPage - i);
            }
            if (currentPage + i <= this.totalPage) {
                pages.add(currentPage + i);
            }
        }

        this.showPrevious = currentPage > 1;
        this.showNext = currentPage < this.totalPage;
        this.showFirstPage = !pages.contains(1);
        this.showEndPage = !pages.contains(this.totalPage);
    }
}
