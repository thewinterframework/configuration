package com.thewinterframework.configurate.feedback;

import com.thewinterframework.configurate.feedback.media.FeedbackMedia;
import java.util.List;
import org.jetbrains.annotations.NotNull;

/** Represents a container for {@link FeedbackMedia}. */
public interface FeedbackMediaContainer {

    @NotNull
    List<FeedbackMedia> medias();
}
