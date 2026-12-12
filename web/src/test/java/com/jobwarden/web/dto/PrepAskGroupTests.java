package com.jobwarden.web.dto;

import java.time.Instant;
import java.util.List;

import com.jobwarden.prep.dto.PrepAsk;
import com.jobwarden.prep.enums.AskKind;
import org.jspecify.annotations.Nullable;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class PrepAskGroupTests {

	@Test
	void groupsTheAsksOnTheSameThingWithTheSameNoteInTheOrderOfEachGroupsFirst() {
		PrepAsk notes = ask(1, AskKind.STUDY, 5L, null);
		PrepAsk plan = ask(2, AskKind.STUDY, null, "Kafka");
		PrepAsk quiz = ask(3, AskKind.QUIZ, 5L, null);
		PrepAsk planQuiz = ask(4, AskKind.QUIZ, null, "Kafka");
		PrepAsk another = ask(5, AskKind.QUIZ, null, "Spring");

		assertThat(PrepAskGroup.of(List.of(notes, plan, quiz, planQuiz, another)))
			.containsExactly(new PrepAskGroup(notes, List.of(notes, quiz)), new PrepAskGroup(plan, List.of(plan, planQuiz)),
					new PrepAskGroup(another, List.of(another)));
		assertThat(PrepAskGroup.of(List.of())).isEmpty();
	}

	private static PrepAsk ask(long id, AskKind kind, @Nullable Long topicId, @Nullable String note) {
		return PrepAsk.builder().id(id).kind(kind).topicId(topicId).note(note).createdAt(Instant.EPOCH).build();
	}

}
