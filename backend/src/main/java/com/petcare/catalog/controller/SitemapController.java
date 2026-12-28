package com.petcare.catalog.controller;

import com.petcare.catalog.domain.Product;
import com.petcare.catalog.domain.ProductStatus;
import com.petcare.catalog.repository.ProductRepository;
import java.util.List;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.util.HtmlUtils;

/**
 * Generates dynamic XML sitemap including public storefront routes and active products.
 */
@RestController
public class SitemapController {

    private final ProductRepository productRepository;
    private final String siteUrl;

    public SitemapController(
            ProductRepository productRepository,
            @Value("${app.site-url:https://mochipet.local}") String siteUrl
    ) {
        this.productRepository = productRepository;
        this.siteUrl = normalizeSiteUrl(siteUrl);
    }

    @GetMapping(value = "/sitemap.xml", produces = MediaType.APPLICATION_XML_VALUE)
    public ResponseEntity<String> getSitemap() {
        List<Product> activeProducts =
                productRepository.findAllByStatusAndDeletedAtIsNullOrderByIdDesc(ProductStatus.ACTIVE);

        StringBuilder xml = new StringBuilder();
        xml.append("<?xml version=\"1.0\" encoding=\"UTF-8\"?>\n");
        xml.append("<urlset xmlns=\"http://www.sitemaps.org/schemas/sitemap/0.9\">\n");
        appendUrl(xml, "/", "daily", "1.0");
        appendUrl(xml, "/products", "daily", "0.9");
        appendUrl(xml, "/services", "weekly", "0.9");

        for (Product product : activeProducts) {
            appendUrl(xml, "/products/" + product.getSlug(), "weekly", "0.8");
        }

        xml.append("</urlset>\n");
        return ResponseEntity.ok()
                .contentType(MediaType.APPLICATION_XML)
                .body(xml.toString());
    }

    private void appendUrl(StringBuilder xml, String path, String changefreq, String priority) {
        String loc = HtmlUtils.htmlEscape(siteUrl + path);
        xml.append("  <url>\n");
        xml.append("    <loc>").append(loc).append("</loc>\n");
        xml.append("    <changefreq>").append(changefreq).append("</changefreq>\n");
        xml.append("    <priority>").append(priority).append("</priority>\n");
        xml.append("  </url>\n");
    }

    private static String normalizeSiteUrl(String url) {
        if (url == null || url.isBlank()) {
            return "https://mochipet.local";
        }
        return url.endsWith("/") ? url.substring(0, url.length() - 1) : url;
    }
}
