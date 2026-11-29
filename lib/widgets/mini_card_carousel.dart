import 'dart:math';
import 'package:flutter/material.dart';
import '../models/flashcard.dart';
import '../theme/app_theme.dart';
import '../services/tts_service.dart';

class MiniCardCarousel extends StatefulWidget {
  final List<Flashcard> cards;
  final Function(Flashcard card, bool isStarred)? onToggleStar;

  const MiniCardCarousel({
    super.key,
    required this.cards,
    this.onToggleStar,
  });

  @override
  State<MiniCardCarousel> createState() => _MiniCardCarouselState();
}

class _MiniCardCarouselState extends State<MiniCardCarousel> {
  final PageController _pageController = PageController(viewportFraction: 0.9);
  int _currentIndex = 0;
  final Map<int, bool> _flippedState = {};

  @override
  void dispose() {
    _pageController.dispose();
    super.dispose();
  }

  void _flipCard(int index) {
    setState(() {
      _flippedState[index] = !(_flippedState[index] ?? false);
    });
  }

  @override
  Widget build(BuildContext context) {
    if (widget.cards.isEmpty) {
      return Container(
        height: 180,
        margin: const EdgeInsets.symmetric(horizontal: 16),
        decoration: BoxDecoration(
          color: AppTheme.cardBg,
          borderRadius: BorderRadius.circular(16),
          border: Border.all(color: AppTheme.borderLight),
        ),
        alignment: Alignment.center,
        child: const Text('Chưa có thẻ nào trong học phần', style: TextStyle(color: AppTheme.textMuted)),
      );
    }

    return Column(
      children: [
        SizedBox(
          height: 200,
          child: PageView.builder(
            controller: _pageController,
            itemCount: widget.cards.length,
            onPageChanged: (idx) {
              setState(() => _currentIndex = idx);
            },
            itemBuilder: (context, index) {
              final card = widget.cards[index];
              final isFlipped = _flippedState[index] ?? false;

              return AnimatedBuilder(
                animation: _pageController,
                builder: (context, child) {
                  return GestureDetector(
                    onTap: () => _flipCard(index),
                    child: Container(
                      margin: const EdgeInsets.symmetric(horizontal: 6, vertical: 8),
                      padding: const EdgeInsets.all(16),
                      decoration: BoxDecoration(
                        color: AppTheme.cardBg,
                        borderRadius: BorderRadius.circular(16),
                        border: Border.all(
                          color: isFlipped ? AppTheme.accentCyan : AppTheme.primaryBlue.withOpacity(0.5),
                          width: 1.5,
                        ),
                        boxShadow: [
                          BoxShadow(
                            color: Colors.black.withOpacity(0.3),
                            blurRadius: 8,
                            offset: const Offset(0, 4),
                          ),
                        ],
                      ),
                      child: Stack(
                        children: [
                          // Top action buttons: Star & TTS
                          Row(
                            mainAxisAlignment: MainAxisAlignment.spaceBetween,
                            children: [
                              IconButton(
                                icon: Icon(
                                  card.isStarred ? Icons.star : Icons.star_border,
                                  color: card.isStarred ? AppTheme.gemGold : AppTheme.textMuted,
                                ),
                                onPressed: () {
                                  if (widget.onToggleStar != null) {
                                    widget.onToggleStar!(card, !card.isStarred);
                                  }
                                },
                              ),
                              Container(
                                padding: const EdgeInsets.symmetric(horizontal: 8, vertical: 4),
                                decoration: BoxDecoration(
                                  color: AppTheme.surfaceBg,
                                  borderRadius: BorderRadius.circular(8),
                                ),
                                child: Text(
                                  isFlipped ? 'Định nghĩa' : 'Thuật ngữ',
                                  style: TextStyle(
                                    color: isFlipped ? AppTheme.accentCyan : AppTheme.primaryBlue,
                                    fontSize: 11,
                                    fontWeight: FontWeight.bold,
                                  ),
                                ),
                              ),
                              IconButton(
                                icon: const Icon(Icons.volume_up, color: AppTheme.textSecondary),
                                onPressed: () {
                                  final textToSpeak = isFlipped ? card.definition : card.term;
                                  TTSService.instance.speak(textToSpeak);
                                },
                              ),
                            ],
                          ),
                          // Card content in center
                          Center(
                            child: Padding(
                              padding: const EdgeInsets.symmetric(horizontal: 16),
                              child: Text(
                                isFlipped ? card.definition : card.term,
                                textAlign: TextAlign.center,
                                style: TextStyle(
                                  fontSize: isFlipped ? 17 : 22,
                                  fontWeight: FontWeight.bold,
                                  color: Colors.white,
                                ),
                                maxLines: 4,
                                overflow: TextOverflow.ellipsis,
                              ),
                            ),
                          ),
                          // Tap to flip hint at bottom
                          Positioned(
                            bottom: 0,
                            left: 0,
                            right: 0,
                            child: Center(
                              child: Text(
                                'Chạm để lật thẻ ↻',
                                style: TextStyle(
                                  color: AppTheme.textMuted.withOpacity(0.7),
                                  fontSize: 11,
                                ),
                              ),
                            ),
                          ),
                        ],
                      ),
                    ),
                  );
                },
              );
            },
          ),
        ),
        // Indicator
        Padding(
          padding: const EdgeInsets.symmetric(horizontal: 16, vertical: 4),
          child: Row(
            mainAxisAlignment: MainAxisAlignment.center,
            children: [
              Text(
                '${_currentIndex + 1} / ${widget.cards.length}',
                style: const TextStyle(
                  color: AppTheme.textSecondary,
                  fontWeight: FontWeight.w600,
                  fontSize: 13,
                ),
              ),
            ],
          ),
        ),
      ],
    );
  }
}
