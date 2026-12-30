package com.ediscope.schema;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Defines loop-nesting triggers inside a transaction set for prettier indentation and folding.
 */
public class LoopRule {
    private final String name;
    private final String triggerTag;
    private final List<String> memberTags;
    private final List<LoopRule> childLoops;

    public LoopRule(String name, String triggerTag, List<String> memberTags, List<LoopRule> childLoops) {
        this.name = name;
        this.triggerTag = triggerTag;
        this.memberTags = memberTags != null ? List.copyOf(memberTags) : List.of();
        this.childLoops = childLoops != null ? List.copyOf(childLoops) : List.of();
    }

    public String getName() {
        return name;
    }

    public String getTriggerTag() {
        return triggerTag;
    }

    public List<String> getMemberTags() {
        return memberTags;
    }

    public List<LoopRule> getChildLoops() {
        return childLoops;
    }

    public boolean acceptsTag(String tag) {
        if (triggerTag.equals(tag) || memberTags.contains(tag)) {
            return true;
        }
        for (LoopRule child : childLoops) {
            if (child.getTriggerTag().equals(tag) || child.acceptsTag(tag)) {
                return true;
            }
        }
        return false;
    }

    /**
     * Release-level container for segments, qualifiers, messages, and loop rules.
     */
    public static class ReleaseCatalog {
        private final String releaseId;
        private final Map<String, SegmentBlueprint> segments = new LinkedHashMap<>();
        private final Map<String, QualifierTable> qualifiers = new LinkedHashMap<>();
        private final Map<String, MessageDescriptor> messages = new LinkedHashMap<>();
        private final Map<String, List<LoopRule>> transactionLoops = new LinkedHashMap<>();

        public ReleaseCatalog(String releaseId) {
            this.releaseId = releaseId;
        }

        public String getReleaseId() {
            return releaseId;
        }

        public ReleaseCatalog addSegment(SegmentBlueprint blueprint) {
            segments.put(blueprint.getTag(), blueprint);
            return this;
        }

        public SegmentBlueprint getSegment(String tag) {
            return segments.get(tag);
        }

        public Map<String, SegmentBlueprint> getSegments() {
            return Collections.unmodifiableMap(segments);
        }

        public QualifierTable getOrCreateQualifier(String qualifierId) {
            return qualifiers.computeIfAbsent(qualifierId, QualifierTable::new);
        }

        public QualifierTable getQualifier(String qualifierId) {
            return qualifierId != null ? qualifiers.get(qualifierId) : null;
        }

        public Map<String, QualifierTable> getQualifiers() {
            return Collections.unmodifiableMap(qualifiers);
        }

        public ReleaseCatalog addMessage(MessageDescriptor descriptor) {
            messages.put(descriptor.code(), descriptor);
            return this;
        }

        public MessageDescriptor getMessage(String code) {
            return code != null ? messages.get(code) : null;
        }

        public Map<String, MessageDescriptor> getMessages() {
            return Collections.unmodifiableMap(messages);
        }

        public ReleaseCatalog setLoops(String transactionCode, List<LoopRule> rules) {
            transactionLoops.put(transactionCode, List.copyOf(rules));
            return this;
        }

        public List<LoopRule> getLoops(String transactionCode) {
            if (transactionCode != null && transactionLoops.containsKey(transactionCode)) {
                return transactionLoops.get(transactionCode);
            }
            return transactionLoops.getOrDefault("*", List.of());
        }
    }
}
