package uga.csx370.criticalhit.models;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import uga.csx370.criticalhit.utility.Format;

/**
 * Page numbers and links for a paged list, e.g. "Prev 1 … 4 5 [6] 7 8 … 42 Next".
 * Mustache can't do math, so every link and flag is prepared here.
 */
public class Pagination {

    // How many page numbers to show on each side of the current page.
    private static final int WINDOW = 2;

    private final int page;
    private final int pageSize;
    private final int totalPages;
    private final int totalItems;
    private final String basePath;
    private final Map<String, String> params;

    /**
     * @param basePath  page URL without a query string, e.g. "/games"
     * @param params    query parameters to keep in every link (blank values are left out)
     * @param requested page number from the URL; moved into range 1..totalPages
     */
    public Pagination(String basePath, Map<String, String> params, int requested, int pageSize, int totalItems) {
        this.basePath = basePath;
        this.params = params;
        this.pageSize = pageSize;
        this.totalItems = totalItems;
        this.totalPages = Math.max(1, (totalItems + pageSize - 1) / pageSize);
        this.page = Math.min(Math.max(requested, 1), totalPages);
    }

    /** The current page, always between 1 and totalPages. */
    public int getPage() {
        return page;
    }

    public int getTotalPages() {
        return totalPages;
    }

    public boolean isMultiplePages() {
        return totalPages > 1;
    }

    public boolean isFirst() {
        return page == 1;
    }

    public boolean isLast() {
        return page == totalPages;
    }

    /** Position of the first item on this page, e.g. 25 on page 2 with 24 per page. */
    public int getFirstItem() {
        return totalItems == 0 ? 0 : (page - 1) * pageSize + 1;
    }

    public int getLastItem() {
        return Math.min(page * pageSize, totalItems);
    }

    public int getTotalItems() {
        return totalItems;
    }

    public String getPrevUrl() {
        return urlFor(page - 1);
    }

    public String getNextUrl() {
        return urlFor(page + 1);
    }

    /** First page, last page, and the pages around the current one, with gaps in between. */
    public List<PageLink> getLinks() {
        List<PageLink> links = new ArrayList<>();
        int previous = 0;
        for (int p = 1; p <= totalPages; p++) {
            boolean shown = p == 1 || p == totalPages || Math.abs(p - page) <= WINDOW;
            if (!shown) {
                continue;
            }
            if (p == previous + 2) {
                // Only one page hidden: show it instead of "…".
                links.add(link(previous + 1));
            } else if (p > previous + 2) {
                links.add(PageLink.GAP);
            }
            links.add(link(p));
            previous = p;
        }
        return links;
    }

    private PageLink link(int number) {
        return new PageLink(number, urlFor(number), number == page, false);
    }

    private String urlFor(int number) {
        StringBuilder url = new StringBuilder(basePath).append('?');
        for (Map.Entry<String, String> param : params.entrySet()) {
            if (!Format.isBlank(param.getValue())) {
                url.append(encode(param.getKey())).append('=').append(encode(param.getValue())).append('&');
            }
        }
        return url.append("page=").append(number).toString();
    }

    private static String encode(String text) {
        return URLEncoder.encode(text, StandardCharsets.UTF_8);
    }

    /** One page number link, or a "…" gap. */
    public static class PageLink {

        static final PageLink GAP = new PageLink(0, "", false, true);

        private final int number;
        private final String url;
        private final boolean current;
        private final boolean gap;

        PageLink(int number, String url, boolean current, boolean gap) {
            this.number = number;
            this.url = url;
            this.current = current;
            this.gap = gap;
        }

        public int getNumber() {
            return number;
        }

        public String getUrl() {
            return url;
        }

        public boolean isCurrent() {
            return current;
        }

        public boolean isGap() {
            return gap;
        }
    }
}
