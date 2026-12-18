package com.bmarpc.acpsiam.bdictionarydev.fragments;

import android.app.Dialog;
import android.os.Bundle;
import android.os.SystemClock;
import com.bmarpc.acpsiam.bdictionarydev.helpers.ReadingSettings;
import android.os.CountDownTimer;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.ListView;
import android.widget.PopupWindow;
import android.widget.RadioButton;
import android.widget.RadioGroup;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.fragment.app.Fragment;

import com.airbnb.lottie.LottieAnimationView;
import com.bmarpc.acpsiam.bdictionarydev.R;
import com.bmarpc.acpsiam.bdictionarydev.helpers.DictionaryStore;
import com.bmarpc.acpsiam.bdictionarydev.helpers.Source;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.chip.Chip;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;

public class QuizFragment extends Fragment {
    private long deadline;
    String correctAnswer, question;
    HashMap<String, String> wrongAnswersHashMap = new HashMap<>();
    HashMap<String, String> correctAnswersHashMap = new HashMap<>();
    HashMap<String, String> skippedAnswersHashMap = new HashMap<>();
    LottieAnimationView quizTimerLottie;
    private TextView questionTextView, questionNumberTextView, quizTimerTextView;
    private RadioButton option1RadioButton, option2RadioButton, option3RadioButton, option4RadioButton;
    private RadioGroup optionsRadioGroup;
    private Button submitButton;
    private List<DictionaryStore.Question> questions;
    private Dialog activeDialog;
    private int currentQuestionIndex;
    private int score;
    private CountDownTimer countDownTimer;


    public View onCreateView(@NonNull LayoutInflater inflater, ViewGroup container, Bundle savedInstanceState) {
        View root = inflater.inflate(R.layout.fragment_quiz, container, false);
        // Initialize the views
        quizTimerTextView = root.findViewById(R.id.quiz_timer_id);
        quizTimerLottie = root.findViewById(R.id.quiz_timer_lottie_id);
        quizTimerLottie.setSaveEnabled(false);
        quizTimerLottie.addLottieOnCompositionLoadedListener(composition -> {
            if (deadline != 0 && isAdded()) syncTimerAnimation();
        });
        questionTextView = root.findViewById(R.id.quiz_question_text_view_id);
        questionNumberTextView = root.findViewById(R.id.quiz_question_number_text_view_id);
        option1RadioButton = root.findViewById(R.id.quiz_option1_radio_button_id);
        option2RadioButton = root.findViewById(R.id.quiz_option2_radio_button_id);
        option3RadioButton = root.findViewById(R.id.quiz_option3_radio_button_id);
        option4RadioButton = root.findViewById(R.id.quiz_option4_radio_button_id);
        optionsRadioGroup = root.findViewById(R.id.quiz_options_radio_group_id);
        submitButton = root.findViewById(R.id.quiz_submit_button_id);


        // Set the initial question index and score
        currentQuestionIndex = 1;
        score = 0;


        if (savedInstanceState != null && savedInstanceState.containsKey("questions")) {
            restoreQuiz(savedInstanceState);
        } else {
            viewQuizStartDialog();
        }

        submitButton.setOnClickListener(v -> {
            // Find the ID of the selected radio button
            int selectedAnswerIndex = optionsRadioGroup.getCheckedRadioButtonId();
            if (selectedAnswerIndex == -1) {
                Toast.makeText(getActivity(), R.string.please_select_an_answer, Toast.LENGTH_SHORT).show();
                return;
            }


            RadioButton radioButton = root.findViewById(selectedAnswerIndex);
            String radioButtonText = radioButton.getText().toString();

            if (radioButtonText.equals(correctAnswer)) {
                // If the radio button contains text similar to the answer the score given
                score++;
                correctAnswersHashMap.put(question, correctAnswer);
            } else {
                wrongAnswersHashMap.put(question, radioButtonText);
            }

            // Move to the next question or show the final score
            if (currentQuestionIndex < questions.size()) {
                currentQuestionIndex++;
                displayQuestion();
                countDownTimer.cancel();
                deadline = 0;
                startCountdownTimer();
            } else {
                countDownTimer.cancel();
                showScore();
            }
        });


        return root;
    }


    private void displayQuestion() {
        DictionaryStore.Question item = questions.get(currentQuestionIndex - 1);
        question = item.word;
        correctAnswer = item.answer;
        List<String> optionsList = item.options;

        // Display the question and shuffled options
        questionTextView.setText(question);
        option1RadioButton.setText(optionsList.get(0));
        option2RadioButton.setText(optionsList.get(1));
        option3RadioButton.setText(optionsList.get(2));
        option4RadioButton.setText(optionsList.get(3));

        optionsRadioGroup.clearCheck();
    }


    private void showScore() {
        quizTimerLottie.pauseAnimation();
        questions = null;
        deadline = 0;
        String scoreMessage = getString(R.string.quiz_outcome, score, currentQuestionIndex);
        Toast.makeText(getActivity(), scoreMessage, Toast.LENGTH_LONG).show();

        submitButton.setEnabled(false);
        activeDialog = new MaterialAlertDialogBuilder(requireContext())
                .setTitle(R.string.quiz_result)
                .setMessage(getString(R.string.quiz_summary, scoreMessage, score,
                        currentQuestionIndex - score - skippedAnswersHashMap.size(), skippedAnswersHashMap.size()))
                .setPositiveButton(R.string.quiz_again, (dialog, which) -> {
                    dialog.dismiss();
                    viewQuizStartDialog();
                }).setNegativeButton(R.string.quiz_finish, (dialog, which) -> {
                    requireActivity().getOnBackPressedDispatcher().onBackPressed();
                    dialog.dismiss();
                }).setCancelable(false).show();

    }


    public void viewQuizStartDialog() {

        submitButton.setEnabled(false);
        final Dialog dialog = new Dialog(requireContext());
        activeDialog = dialog;
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE);
        dialog.setCancelable(true);
        dialog.setContentView(R.layout.dialog_quiz_options);


        // Assign the views with IDs to variables
        Chip wordsChip = dialog.findViewById(R.id.quiz_start_words_chip_id);
        Chip idiomsChip = dialog.findViewById(R.id.quiz_start_idioms_chip_id);
        Chip proverbsChip = dialog.findViewById(R.id.quiz_start_proverbs_chip_id);
        Chip prepositionsChip = dialog.findViewById(R.id.quiz_start_prepositions_chip_id);
        Chip numberOfQuestionsChip = dialog.findViewById(R.id.quiz_start_number_of_qurstions_chip_id);
        MaterialButton startButton = dialog.findViewById(R.id.quiz_dialog_start_button_id);
        MaterialButton cancelButton = dialog.findViewById(R.id.quiz_dialog_cancel_button_id);
        final String[] selectedNumberOfQuestions = {"10"};


        numberOfQuestionsChip.setOnClickListener(v -> {
            View popupView = LayoutInflater.from(getContext()).inflate(R.layout.dropdown_menu_layout, new android.widget.FrameLayout(requireContext()), false);

            final String[] items = {"10", "20", "30"};

            // Create the PopupWindow
            final PopupWindow popupWindow = new PopupWindow(popupView, numberOfQuestionsChip.getWidth(), ViewGroup.LayoutParams.WRAP_CONTENT, true);
            popupView.setBackgroundResource(R.drawable.custom_dropdown_menu_item_background);

            // Set the items for the dropdown menu
            ListView listView = popupView.findViewById(R.id.dropdown_list_view);
            ArrayAdapter<String> adapter = new ArrayAdapter<>(getContext(), android.R.layout.simple_list_item_1, items);
            listView.setAdapter(adapter);

            // Set an item click listener for the dropdown menu
            listView.setOnItemClickListener((parent, view, position, id) -> {
                selectedNumberOfQuestions[0] = items[position];
                numberOfQuestionsChip.setText(getString(R.string.number_of_questions, selectedNumberOfQuestions[0]));
                popupWindow.dismiss();
            });

            // Show the dropdown menu below the Chip
            popupWindow.showAsDropDown(numberOfQuestionsChip);
        });


        startButton.setOnClickListener(v -> {
            List<Source> selected = new ArrayList<>();
            if (wordsChip.isChecked()) selected.add(Source.WORDS);
            if (idiomsChip.isChecked()) selected.add(Source.IDIOMS);
            if (proverbsChip.isChecked()) selected.add(Source.PROVERBS);
            if (prepositionsChip.isChecked()) selected.add(Source.PREPOSITIONS);
            if (selected.isEmpty()) {
                Toast.makeText(requireContext(), R.string.choose_category, Toast.LENGTH_SHORT).show();
                return;
            }
            int count = Integer.parseInt(selectedNumberOfQuestions[0]);
            DictionaryStore store = DictionaryStore.get(requireContext());
            startButton.setEnabled(false);
            store.run(getViewLifecycleOwner(), () -> store.quiz(selected, count), result -> {
                if (!dialog.isShowing()) return;
                questions = result;
                currentQuestionIndex = 1;
                score = 0;
                wrongAnswersHashMap.clear();
                correctAnswersHashMap.clear();
                skippedAnswersHashMap.clear();
                dialog.dismiss();
                submitButton.setEnabled(true);
                displayQuestion();
                startCountdownTimer();
            }, () -> {
                startButton.setEnabled(true);
                Toast.makeText(requireContext(), R.string.database_error, Toast.LENGTH_SHORT).show();
            });
        });

        cancelButton.setOnClickListener(v -> {
            requireActivity().getOnBackPressedDispatcher().onBackPressed();
            dialog.dismiss();
        });


        dialog.setOnCancelListener(dialog1 -> {
            requireActivity().getOnBackPressedDispatcher().onBackPressed();
            dialog1.dismiss();
        });


        dialog.show();
        Window window = dialog.getWindow();
        assert window != null;
        window.setLayout(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        dialog.getWindow().setBackgroundDrawableResource(android.R.color.transparent);
    }


    private void syncTimerAnimation() {
        long duration = new ReadingSettings(requireContext()).quizSeconds() * 1000L;
        long remaining = Math.max(0L, deadline - SystemClock.elapsedRealtime());
        quizTimerLottie.setSpeed((float) quizTimerLottie.getDuration() / duration);
        quizTimerLottie.setProgress(1f - Math.min(1f, (float) remaining / duration));
        if (remaining > 0) quizTimerLottie.resumeAnimation();
    }

    private void startCountdownTimer() {


        questionNumberTextView.setText(getString(R.string.question, currentQuestionIndex));
        int seconds = new ReadingSettings(requireContext()).quizSeconds();
        long duration = seconds * 1000L;
        long remaining = deadline > 0 ? Math.max(1L, deadline - SystemClock.elapsedRealtime()) : duration;
        deadline = SystemClock.elapsedRealtime() + remaining;
        quizTimerTextView.setText(String.valueOf((remaining + 999) / 1000));
        if (quizTimerLottie.getComposition() != null) syncTimerAnimation();

        countDownTimer = new CountDownTimer(remaining, 1000) {
            @Override
            public void onTick(long millisUntilFinished) {
                quizTimerTextView.setText(String.valueOf((millisUntilFinished + 999) / 1000));

            }

            @Override
            public void onFinish() {
                skippedAnswersHashMap.put(question, correctAnswer);

                // Move to the next question or show the final score
                if (currentQuestionIndex < questions.size()) {
                    currentQuestionIndex++;
                    displayQuestion();
                    deadline = 0;
                    startCountdownTimer();
                } else {
                    showScore();
                }
            }
        };

        // Start the countdown timer
        countDownTimer.start();
    }


    @Override public void onSaveInstanceState(@NonNull Bundle out) {
        super.onSaveInstanceState(out);
        if (questions == null) return;
        out.putSerializable("questions", new ArrayList<>(questions));
        out.putInt("index", currentQuestionIndex);
        out.putInt("score", score);
        out.putLong("deadline", deadline);
        out.putSerializable("right", correctAnswersHashMap);
        out.putSerializable("wrong", wrongAnswersHashMap);
        out.putSerializable("skipped", skippedAnswersHashMap);
    }

    @SuppressWarnings({"unchecked", "deprecation"})
    private void restoreQuiz(Bundle state) {
        questions = (List<DictionaryStore.Question>) state.getSerializable("questions");
        currentQuestionIndex = state.getInt("index");
        score = state.getInt("score");
        deadline = state.getLong("deadline");
        correctAnswersHashMap = (HashMap<String, String>) state.getSerializable("right");
        wrongAnswersHashMap = (HashMap<String, String>) state.getSerializable("wrong");
        skippedAnswersHashMap = (HashMap<String, String>) state.getSerializable("skipped");
        displayQuestion();
        startCountdownTimer();
    }

    @Override public void onDestroyView() {
        if (countDownTimer != null) countDownTimer.cancel();
        quizTimerLottie.removeAllLottieOnCompositionLoadedListener();
        if (activeDialog != null) activeDialog.dismiss();
        super.onDestroyView();
    }
}
