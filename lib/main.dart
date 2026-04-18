import 'package:flutter/material.dart';
import 'screens/usage_stats_screen.dart';
void main() {
  runApp(const AppUsageTrackerApp());
}
class AppUsageTrackerApp extends StatelessWidget {
  const AppUsageTrackerApp({Key? key}) : super(key: key);
  @override
  Widget build(BuildContext context) {
    return MaterialApp(
      title: 'App Usage Tracker',
      debugShowCheckedModeBanner: false,
      theme: ThemeData(
        primarySwatch: Colors.deepPurple,
        useMaterial3: true,
        appBarTheme: const AppBarTheme(
          centerTitle: true,
          elevation: 0,
        ),
      ),
      home: const UsageStatsScreen(),
    );
  }
}