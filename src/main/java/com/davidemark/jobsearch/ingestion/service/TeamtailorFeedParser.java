package com.davidemark.jobsearch.ingestion.service;

import com.davidemark.jobsearch.ingestion.dto.FeedPosting;
import com.davidemark.jobsearch.ingestion.dto.ParsedFeed;
import java.io.IOException;
import java.io.InputStream;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;
import javax.xml.XMLConstants;
import javax.xml.parsers.DocumentBuilderFactory;
import javax.xml.parsers.ParserConfigurationException;
import org.springframework.stereotype.Component;
import org.w3c.dom.Element;
import org.w3c.dom.Node;
import org.w3c.dom.NodeList;
import org.xml.sax.SAXException;

/**
 * Reads the RSS feed that Teamtailor career sites publish (see docs/adr/0004).
 *
 * An item needs an identifier (guid), a title and a link; otherwise it is skipped,
 * because without them it cannot be stored or de-duplicated. The description is kept
 * as received (HTML): cleaning it is a separate step.
 */
@Component
public class TeamtailorFeedParser {

    public ParsedFeed parse(InputStream xml) {
        NodeList items;
        String company;
        try {
            org.w3c.dom.Document document = newBuilderFactory().newDocumentBuilder().parse(xml);
            items = document.getElementsByTagName("item");
            company = companyName(document);
        } catch (ParserConfigurationException | SAXException | IOException e) {
            throw new FeedParseException("Could not read the feed", e);
        }

        List<FeedPosting> postings = new ArrayList<>();
        int skipped = 0;
        for (int i = 0; i < items.getLength(); i++) {
            Element item = (Element) items.item(i);
            String guid = text(item, "guid");
            String title = text(item, "title");
            String link = text(item, "link");
            if (guid == null || title == null || link == null) {
                skipped++;
                continue;
            }
            postings.add(new FeedPosting(guid, title, text(item, "description"), link,
                    date(text(item, "pubDate")), countries(item), isFullyRemote(text(item, "remoteStatus")), company));
        }
        return new ParsedFeed(postings, skipped);
    }

    /**
     * The company is the title of the feed itself (the first "title" inside "channel", not the one of an
     * item): Teamtailor puts the name of the career site there. The items have no company field, only
     * a department. Null if the feed has no title (docs/adr/0027).
     */
    private static String companyName(org.w3c.dom.Document document) {
        NodeList channels = document.getElementsByTagName("channel");
        if (channels.getLength() == 0) {
            return null;
        }
        for (org.w3c.dom.Node child = channels.item(0).getFirstChild(); child != null; child = child.getNextSibling()) {
            if (child instanceof Element element && "title".equals(element.getTagName())) {
                String name = element.getTextContent() == null ? "" : element.getTextContent().trim();
                return name.isEmpty() ? null : name;
            }
        }
        return null;
    }

    /** Feeds come from outside, so DOCTYPE and external entities are refused (XXE). */
    private static DocumentBuilderFactory newBuilderFactory() throws ParserConfigurationException {
        DocumentBuilderFactory factory = DocumentBuilderFactory.newInstance();
        factory.setFeature(XMLConstants.FEATURE_SECURE_PROCESSING, true);
        factory.setFeature("http://apache.org/xml/features/disallow-doctype-decl", true);
        factory.setXIncludeAware(false);
        factory.setExpandEntityReferences(false);
        return factory;
    }

    /** Text of the direct child element with this name, or null if missing or blank. */
    private static String text(Element item, String name) {
        for (Node child = item.getFirstChild(); child != null; child = child.getNextSibling()) {
            if (child instanceof Element e && name.equals(e.getTagName())) {
                String value = e.getTextContent().trim();
                return value.isEmpty() ? null : value;
            }
        }
        return null;
    }

    /** Countries of the locations of the item, in the order of the feed, without repeats. */
    private static List<String> countries(Element item) {
        List<String> countries = new ArrayList<>();
        for (Node child = item.getFirstChild(); child != null; child = child.getNextSibling()) {
            if (child instanceof Element locations && "tt:locations".equals(locations.getTagName())) {
                NodeList list = locations.getElementsByTagName("tt:country");
                for (int i = 0; i < list.getLength(); i++) {
                    String country = list.item(i).getTextContent().trim();
                    if (!country.isEmpty() && !countries.contains(country)) {
                        countries.add(country);
                    }
                }
            }
        }
        return countries;
    }

    /**
     * Values seen in real feeds are none, onsite and hybrid. "fully" is the value Teamtailor uses
     * for a job that is fully remote; it was not seen in a real feed yet (docs/adr/0025), so a
     * few likely spellings are accepted and every other value means "not fully remote".
     */
    private static boolean isFullyRemote(String remoteStatus) {
        if (remoteStatus == null) {
            return false;
        }
        String value = remoteStatus.trim().toLowerCase(java.util.Locale.ROOT);
        return value.equals("fully") || value.equals("full") || value.equals("remote");
    }

    private static Instant date(String value) {
        if (value == null) {
            return null;
        }
        try {
            return OffsetDateTime.parse(value, DateTimeFormatter.RFC_1123_DATE_TIME).toInstant();
        } catch (DateTimeParseException e) {
            return null;
        }
    }
}
