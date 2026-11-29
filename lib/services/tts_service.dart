import 'package:flutter_tts/flutter_tts.dart';

class TTSService {
  static final TTSService instance = TTSService._init();
  FlutterTts? _flutterTts;
  bool _isInitialized = false;

  TTSService._init();

  Future<void> _initTTS() async {
    if (_isInitialized) return;
    try {
      _flutterTts = FlutterTts();
      await _flutterTts?.setSpeechRate(0.5);
      await _flutterTts?.setVolume(1.0);
      await _flutterTts?.setPitch(1.0);
      _isInitialized = true;
    } catch (e) {
      // Fallback gracefully on devices without TTS engine
      _isInitialized = false;
    }
  }

  bool _isVietnamese(String text) {
    final viRegex = RegExp(r'[àáạảãâầấậẩẫăằắặẳẵèéẹẻẽêềếệểễìíịỉĩòóọỏõôồốộổỗơờớợởỡùúụủũưừứựửữỳýỵỷỹđ]', caseSensitive: false);
    return viRegex.hasMatch(text);
  }

  Future<void> speak(String text, {String? language}) async {
    if (text.trim().isEmpty) return;
    try {
      await _initTTS();
      if (_flutterTts == null) return;

      String targetLang = language ?? (_isVietnamese(text) ? 'vi-VN' : 'en-US');
      await _flutterTts!.setLanguage(targetLang);
      await _flutterTts!.speak(text);
    } catch (_) {
      // Safe catch for simulator or unsupported environment
    }
  }

  Future<void> stop() async {
    try {
      await _flutterTts?.stop();
    } catch (_) {}
  }
}
